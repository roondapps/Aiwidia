#include "rondapps_llm.h"

#include <llama.h>

#include <algorithm>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

namespace {
std::mutex g_mutex;
llama_model * g_model = nullptr;
llama_context * g_context = nullptr;
llama_sampler * g_sampler = nullptr;
const llama_vocab * g_vocab = nullptr;
bool g_backend_initialized = false;

void release_locked() {
    if (g_sampler != nullptr) {
        llama_sampler_free(g_sampler);
        g_sampler = nullptr;
    }
    if (g_context != nullptr) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model != nullptr) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    g_vocab = nullptr;
}

int32_t thread_count() {
    const unsigned int n = std::thread::hardware_concurrency();
    return static_cast<int32_t>(std::max(2u, std::min(n == 0 ? 4u : n, 8u)));
}
} // namespace

extern "C" int rondapps_llm_initialize(const char * model_path) {
    if (model_path == nullptr || model_path[0] == '\0') {
        return -1;
    }

    std::lock_guard<std::mutex> lock(g_mutex);
    release_locked();
    if (!g_backend_initialized) {
        llama_backend_init();
        g_backend_initialized = true;
    }

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0; // CPU-first for broad Android and Windows compatibility.
    g_model = llama_model_load_from_file(model_path, model_params);
    if (g_model == nullptr) {
        release_locked();
        return -2;
    }

    llama_context_params context_params = llama_context_default_params();
    context_params.n_ctx = 4096;
    context_params.n_batch = 512;
    context_params.n_ubatch = 256;
    context_params.n_threads = thread_count();
    context_params.n_threads_batch = thread_count();
    g_context = llama_init_from_model(g_model, context_params);
    if (g_context == nullptr) {
        release_locked();
        return -3;
    }

    g_vocab = llama_model_get_vocab(g_model);
    llama_sampler_chain_params sampler_params = llama_sampler_chain_default_params();
    g_sampler = llama_sampler_chain_init(sampler_params);
    if (g_sampler == nullptr || g_vocab == nullptr) {
        release_locked();
        return -4;
    }
    llama_sampler_chain_add(g_sampler, llama_sampler_init_greedy());
    return 0;
}

extern "C" int rondapps_llm_generate(const char * prompt, char * output, std::size_t output_capacity) {
    if (prompt == nullptr || output == nullptr || output_capacity == 0) {
        return -1;
    }
    output[0] = '\0';

    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_model == nullptr || g_context == nullptr || g_sampler == nullptr || g_vocab == nullptr) {
        return -2;
    }

    // Each request is isolated; prior chat state is never silently carried into the next request.
    llama_memory_clear(llama_get_memory(g_context), true);

    const std::size_t prompt_len = std::strlen(prompt);
    if (prompt_len > 64 * 1024) {
        return -3;
    }

    // Prefer the model's embedded chat template so instruct GGUF models receive
    // the role markers and assistant prefix they were trained to expect.
    std::string formatted_prompt(prompt);
    const char * chat_template = llama_model_chat_template(g_model, nullptr);
    if (chat_template != nullptr && chat_template[0] != '\0') {
        const llama_chat_message message = {"user", prompt};
        std::vector<char> formatted(std::max<std::size_t>(4096, prompt_len * 4 + 1024));
        int32_t formatted_size = llama_chat_apply_template(
            chat_template, &message, 1, true, formatted.data(),
            static_cast<int32_t>(formatted.size()));
        if (formatted_size < 0) {
            return -9;
        }
        if (static_cast<std::size_t>(formatted_size) >= formatted.size()) {
            formatted.resize(static_cast<std::size_t>(formatted_size) + 1);
            formatted_size = llama_chat_apply_template(
                chat_template, &message, 1, true, formatted.data(),
                static_cast<int32_t>(formatted.size()));
        }
        if (formatted_size < 0 || static_cast<std::size_t>(formatted_size) >= formatted.size()) {
            return -9;
        }
        formatted_prompt.assign(formatted.data(), static_cast<std::size_t>(formatted_size));
    }

    if (formatted_prompt.size() > 64 * 1024) {
        return -3;
    }
    std::vector<llama_token> tokens(std::max<std::size_t>(256, formatted_prompt.size() + 16));
    int32_t token_count = llama_tokenize(
        g_vocab, formatted_prompt.c_str(), static_cast<int32_t>(formatted_prompt.size()), tokens.data(),
        static_cast<int32_t>(tokens.size()), true, true);
    if (token_count < 0) {
        tokens.resize(static_cast<std::size_t>(-token_count));
        token_count = llama_tokenize(
            g_vocab, formatted_prompt.c_str(), static_cast<int32_t>(formatted_prompt.size()), tokens.data(),
            static_cast<int32_t>(tokens.size()), true, true);
    }
    if (token_count <= 0 || static_cast<uint32_t>(token_count) >= llama_n_ctx(g_context)) {
        return -4;
    }
    tokens.resize(static_cast<std::size_t>(token_count));

    std::vector<llama_pos> positions(tokens.size());
    std::vector<int32_t> seq_counts(tokens.size(), 1);
    std::vector<llama_seq_id> seq_ids(tokens.size(), 0);
    std::vector<llama_seq_id *> seq_ptrs(tokens.size(), nullptr);
    std::vector<int8_t> logits(tokens.size(), 0);
    for (std::size_t i = 0; i < tokens.size(); ++i) {
        positions[i] = static_cast<llama_pos>(i);
        seq_ptrs[i] = &seq_ids[i];
    }
    logits.back() = 1;

    llama_batch batch{};
    batch.n_tokens = token_count;
    batch.token = tokens.data();
    batch.pos = positions.data();
    batch.n_seq_id = seq_counts.data();
    batch.seq_id = seq_ptrs.data();
    batch.logits = logits.data();

    if (llama_decode(g_context, batch) != 0) {
        return -5;
    }

    std::size_t used = 0;
    const llama_token eos = llama_vocab_eos(g_vocab);
    const llama_token eot = llama_vocab_eot(g_vocab);
    // Never decode beyond the model context window. The prompt already
    // occupies token_count positions, so generation is limited to the
    // remaining context slots even when the user submits a very long prompt.
    const int32_t remaining_context = static_cast<int32_t>(llama_n_ctx(g_context)) - token_count;
    const int32_t max_new_tokens = remaining_context;
    for (int32_t step = 0; step < max_new_tokens; ++step) {
        const llama_token token = llama_sampler_sample(g_sampler, g_context, -1);
        if (token == eos || token == eot) {
            break;
        }

        char piece[512];
        const int32_t piece_len = llama_token_to_piece(g_vocab, token, piece,
                                                        static_cast<int32_t>(sizeof(piece)), 0, true);
        if (piece_len < 0) {
            return -6;
        }
        if (piece_len > 0) {
            if (used + static_cast<std::size_t>(piece_len) >= output_capacity) {
                output[used] = '\0';
                return -7;
            }
            std::memcpy(output + used, piece, static_cast<std::size_t>(piece_len));
            used += static_cast<std::size_t>(piece_len);
            output[used] = '\0';
        }

        llama_token next = token;
        llama_pos pos = static_cast<llama_pos>(token_count + step);
        int32_t one_seq = 1;
        llama_seq_id seq_id = 0;
        llama_seq_id * seq_ptr = &seq_id;
        int8_t want_logits = 1;
        llama_batch next_batch{};
        next_batch.n_tokens = 1;
        next_batch.token = &next;
        next_batch.pos = &pos;
        next_batch.n_seq_id = &one_seq;
        next_batch.seq_id = &seq_ptr;
        next_batch.logits = &want_logits;
        if (llama_decode(g_context, next_batch) != 0) {
            break;
        }
    }
    return used == 0 ? -8 : 0;
}

extern "C" void rondapps_llm_shutdown(void) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_locked();
    if (g_backend_initialized) {
        llama_backend_free();
        g_backend_initialized = false;
    }
}
