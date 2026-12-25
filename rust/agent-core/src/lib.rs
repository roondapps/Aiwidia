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
    fn inference_stub_never_claims_model_is_running() {
        assert!(InferenceUnavailable.generate("test").is_err());
    }
}
