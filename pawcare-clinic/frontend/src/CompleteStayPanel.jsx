import { useState } from "react";
import { completeStay } from "./api/staysApi";

export default function CompleteStayPanel({ stay, onUpdated, onClose }) {
  const [loyaltyCode, setLoyaltyCode] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setIsSaving(true);
    setError("");
    try {
      const data = await completeStay(stay.id, loyaltyCode);
      await onUpdated(data.stay);
    } catch (err) {
      setError(err.message);
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <section aria-label={`Hoàn tất đơn #${stay.id}`}>
      <button type="button" className="secondary" onClick={onClose} disabled={isSaving}>Đóng</button>
      {stay.status === "BOOKED" && (
        <form className="filter-row" onSubmit={handleSubmit}>
          <label>
            Mã ưu đãi (không bắt buộc)
            <input value={loyaltyCode} onChange={(event) => setLoyaltyCode(event.target.value)} />
          </label>
          <button type="submit" disabled={isSaving}>Xác nhận hoàn tất</button>
        </form>
      )}
      {error && <p className="banner err" role="alert">{error}</p>}
    </section>
  );
}
