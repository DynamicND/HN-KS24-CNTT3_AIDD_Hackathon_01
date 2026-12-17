import { useEffect, useState } from "react";
import { fetchRescheduleHistory, rescheduleStay } from "./api/staysApi";

export default function ReschedulePanel({ stay, today, mode, onUpdated, onClose }) {
  const [newDate, setNewDate] = useState("");
  const [history, setHistory] = useState(null);
  const [fee, setFee] = useState(null);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState("");
  const canReschedule = mode === "reschedule" && stay.status === "BOOKED";

  useEffect(() => {
    if (mode !== "history") return;
    let active = true;
    fetchRescheduleHistory(stay.id)
      .then((data) => {
        if (active) setHistory(data.history);
      })
      .catch((err) => {
        if (active) setError(err.message);
      });
    return () => { active = false; };
  }, [stay.id, mode]);

  async function handleSubmit(event) {
    event.preventDefault();
    setIsSaving(true);
    setError("");
    setFee(null);
    try {
      const data = await rescheduleStay(stay.id, newDate);
      setFee(data.fee);
      setHistory(data.history);
      setNewDate("");
      await onUpdated();
    } catch (err) {
      setError(err.message);
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <section aria-label={`Đổi ngày và lịch sử đơn #${stay.id}`}>
      <button type="button" className="secondary" onClick={onClose} disabled={isSaving}>
        Đóng
      </button>
      {canReschedule && (
        <form className="filter-row" onSubmit={handleSubmit}>
          <label>
            Ngày nhận mới
            <input
              type="date"
              min={today}
              value={newDate}
              onChange={(event) => setNewDate(event.target.value)}
              required
            />
          </label>
          <button type="submit" disabled={isSaving}>Lưu ngày mới</button>
        </form>
      )}
      {error && <p className="banner err" role="alert">{error}</p>}
      {fee !== null && <p role="status">Phí lần đổi này: {fee.toLocaleString("vi-VN")} VND</p>}
      {mode === "history" && history === null && !error && <p>Đang tải lịch sử…</p>}
      {history !== null && (
        <div>
          <h4>Lịch sử đổi ngày đơn #{stay.id}</h4>
          {history.length === 0 ? <p>Chưa có lần đổi ngày nào được lưu.</p> : (
            <ul>
              {history.map((entry) => (
                <li key={entry.id}>
                  {entry.oldDate} → {entry.newDate} · Báo trước {entry.daysBefore} ngày
                  {" · "}Phí {entry.fee.toLocaleString("vi-VN")} VND · Thực hiện ngày {entry.createdAt}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </section>
  );
}
