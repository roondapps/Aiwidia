use std::ffi::CStr;
use std::os::raw::c_char;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::ptr;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Intent { Greeting, PriceInquiry, OrderRequest, Negotiation, Complaint, GeneralQuestion, Unknown }

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Handling { AutoReplyAllowed, OwnerReviewRequired }

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Decision {
    pub intent: Intent,
    pub handling: Handling,
    pub reason: &'static str,
}

pub trait InferenceBackend {
    fn generate(&self, prompt: &str) -> Result<String, String>;
}

pub struct InferenceUnavailable;

impl InferenceBackend for InferenceUnavailable {
    fn generate(&self, _prompt: &str) -> Result<String, String> {
        Err("Mesin AI lokal belum dipasang. Permintaan diteruskan kepada admin.".into())
    }
}

/// Deterministic safety gate. It must run before any generated answer is sent.
pub fn evaluate(message: &str, exact_manual_price_available: bool) -> Decision {
    let text = message.trim().to_lowercase();
    if text.is_empty() {
        return handoff(Intent::Unknown, "Pesan kosong atau tidak dapat dipahami.");
    }
    if contains_any(&text, &["negosiasi", "nego", "diskon", "discount", "potongan harga", "lebih murah", "bisa kurang", "harga khusus"]) {
        return handoff(Intent::Negotiation, "Negosiasi dan permintaan diskon harus ditangani pemilik.");
    }
    if contains_any(&text, &["komplain", "keluhan", "kecewa", "salah kirim", "rusak", "cacat", "terlambat", "tidak sesuai", "refund", "pengembalian"]) {
        return handoff(Intent::Complaint, "Keluhan pelanggan harus ditinjau pemilik.");
    }
    if contains_any(&text, &["harga", "berapa", "biaya", "ongkos", "per pcs", "per potong"]) {
        return if exact_manual_price_available {
            Decision { intent: Intent::PriceInquiry, handling: Handling::AutoReplyAllowed, reason: "Harga tersedia dari daftar harga manual." }
        } else {
            handoff(Intent::PriceInquiry, "Harga manual belum tersedia; AI dilarang menebak harga.")
        };
    }
    if contains_any(&text, &["pesan", "order", "buatkan", "produksi", "pemesanan"]) {
        return handoff(Intent::OrderRequest, "Permintaan pesanan memerlukan pemeriksaan detail dan persetujuan pemilik.");
    }
    if contains_any(&text, &["halo", "hai", "selamat pagi", "selamat siang", "selamat sore", "selamat malam"]) {
        return Decision { intent: Intent::Greeting, handling: Handling::AutoReplyAllowed, reason: "Salam umum berisiko rendah." };
    }
    handoff(Intent::GeneralQuestion, "Pertanyaan belum memiliki jawaban terverifikasi; perlu pemeriksaan.")
}

pub fn manual_price_reply(product_name: &str, price_rupiah: Option<i64>) -> String {
    match price_rupiah {
        None => format!("Maaf, harga {product_name} belum tersedia dalam daftar harga kami. Saya teruskan pertanyaan ini kepada admin."),
        Some(price) if price < 0 => format!("Harga {product_name} belum dapat diverifikasi. Saya teruskan pertanyaan ini kepada admin."),
        Some(price) => format!("Harga {product_name} sesuai daftar harga manual adalah Rp{price}. Konfirmasi spesifikasi dan jumlah dibantu admin."),
    }
}

fn contains_any(text: &str, terms: &[&str]) -> bool {
    terms.iter().any(|term| text.contains(term))
}

fn handoff(intent: Intent, reason: &'static str) -> Decision {
    Decision { intent, handling: Handling::OwnerReviewRequired, reason }
}

fn json_escape(input: &str) -> String {
    let mut out = String::with_capacity(input.len() + 8);
    for ch in input.chars() {
        match ch {
            '"' => out.push_str("\\\""),
            '\\' => out.push_str("\\\\"),
            '\n' => out.push_str("\\n"),
            '\r' => out.push_str("\\r"),
            '\t' => out.push_str("\\t"),
            c if c.is_control() => out.push(' '),
            c => out.push(c),
        }
    }
    out
}

/// C ABI: evaluate one Indonesian customer message and write a compact JSON decision.
/// Returns bytes required including NUL, or a negative error code.
/// SAFETY: message must point to a valid NUL-terminated UTF-8 byte string.
/// output must point to a writable buffer of output_capacity bytes when non-null.
#[no_mangle]
pub unsafe extern "C" fn rondapps_agent_evaluate_json(
    message: *const c_char,
    exact_manual_price_available: u8,
    output: *mut c_char,
    output_capacity: usize,
) -> isize {
    if message.is_null() {
        return -1;
    }
    let result = catch_unwind(AssertUnwindSafe(|| {
        let input = CStr::from_ptr(message).to_string_lossy();
        let decision = evaluate(&input, exact_manual_price_available != 0);
        let intent = match decision.intent {
            Intent::Greeting => "greeting",
            Intent::PriceInquiry => "price_inquiry",
            Intent::OrderRequest => "order_request",
            Intent::Negotiation => "negotiation",
            Intent::Complaint => "complaint",
            Intent::GeneralQuestion => "general_question",
            Intent::Unknown => "unknown",
        };
        let handling = match decision.handling {
            Handling::AutoReplyAllowed => "auto_reply_allowed",
            Handling::OwnerReviewRequired => "owner_review_required",
        };
        let json = format!(
            "{{\"intent\":\"{}\",\"handling\":\"{}\",\"reason\":\"{}\"}}",
            intent, handling, json_escape(decision.reason)
        );
        let bytes = json.as_bytes();
        let required = bytes.len() + 1;
        if !output.is_null() && output_capacity >= required {
            ptr::copy_nonoverlapping(bytes.as_ptr(), output.cast::<u8>(), bytes.len());
            *output.add(bytes.len()) = 0;
        }
        required as isize
    }));
    result.unwrap_or(-2)
}

#[no_mangle]
pub extern "C" fn rondapps_agent_api_version() -> u32 {
    1
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn greeting_is_low_risk() {
        assert_eq!(evaluate("Halo, selamat pagi", false).handling, Handling::AutoReplyAllowed);
    }
    #[test]
    fn unknown_price_goes_to_owner() {
        let d = evaluate("Berapa harga seragam?", false);
        assert_eq!(d.intent, Intent::PriceInquiry);
        assert_eq!(d.handling, Handling::OwnerReviewRequired);
    }
    #[test]
    fn known_manual_price_can_be_answered() {
        assert_eq!(evaluate("Berapa harga produk?", true).handling, Handling::AutoReplyAllowed);
    }
    #[test]
    fn discount_always_goes_to_owner() {
        assert_eq!(evaluate("Bisa kurang? Minta diskon.", true).handling, Handling::OwnerReviewRequired);
    }
    #[test]
    fn complaints_go_to_owner() {
        assert_eq!(evaluate("Barang cacat, saya komplain", false).intent, Intent::Complaint);
    }
    #[test]
    fn order_request_requires_approval() {
        assert_eq!(evaluate("Saya mau pesan 100 pcs", false).intent, Intent::OrderRequest);
    }
    #[test]
    fn missing_price_is_never_guessed() {
        let reply = manual_price_reply("Kemeja custom", None);
        assert!(reply.contains("belum tersedia"));
        assert!(reply.contains("admin"));
    }
    #[test]
    fn c_abi_returns_json_decision() {
        use std::ffi::{CStr, CString};
        let message = CString::new("Halo, selamat pagi").unwrap();
        let mut output = [0_i8; 512];
        let written = unsafe {
            rondapps_agent_evaluate_json(message.as_ptr(), 0, output.as_mut_ptr(), output.len())
        };
        assert!(written > 1);
        let json = unsafe { CStr::from_ptr(output.as_ptr()) }.to_str().unwrap();
        assert!(json.contains("\\"greeting\\""));
        assert!(json.contains("\\"auto_reply_allowed\\""));
    }

    #[test]
    fn c_abi_reports_required_capacity_without_overflow() {
        use std::ffi::CString;
        let message = CString::new("Halo").unwrap();
        let mut tiny = [0_i8; 2];
        let required = unsafe {
            rondapps_agent_evaluate_json(message.as_ptr(), 0, tiny.as_mut_ptr(), tiny.len())
        };
        assert!(required > tiny.len() as isize);
        assert_eq!(tiny[0], 0);
    }

    #[test]
    fn c_abi_rejects_null_message() {
        let result = unsafe {
            rondapps_agent_evaluate_json(std::ptr::null(), 0, std::ptr::null_mut(), 0)
        };
        assert_eq!(result, -1);
    }

    #[test]
    fn inference_stub_never_claims_model_is_running() {
        assert!(InferenceUnavailable.generate("test").is_err());
    }
}
