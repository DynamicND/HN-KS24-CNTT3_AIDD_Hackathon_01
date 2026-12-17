import { useState } from "react";
import { fetchDailyReport } from "./api/staysApi";

export default function DailyReport() {
  const [date, setDate] = useState("");
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setLoading(true);
    setError("");
    setReport(null);
    try {
      setReport(await fetchDailyReport(date));
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="card" aria-labelledby="daily-report-heading">
      <h3 id="daily-report-heading">Báo cáo theo ngày</h3>
      <form className="filter-row" onSubmit={handleSubmit}>
        <label>
          Ngày báo cáo
          <input type="date" value={date} onChange={(event) => setDate(event.target.value)} required />
        </label>
        <button type="submit" disabled={loading}>Xem báo cáo</button>
      </form>
      {error && <p className="banner err" role="alert">{error}</p>}
      {report && (
        <>
          <h4>Công suất ngày {report.date}</h4>
          <table>
            <thead><tr><th>Loại chuồng</th><th>Đã đặt</th><th>Còn trống</th></tr></thead>
            <tbody>
              {Object.entries(report.occupancy).map(([type, occupancy]) => (
                <tr key={type}><th scope="row">{type}</th><td>{occupancy.booked}</td><td>{occupancy.available}</td></tr>
              ))}
            </tbody>
          </table>
          <h4>Doanh thu ngày {report.date}</h4>
          <table>
            <thead>
              <tr><th>Số đơn hoàn tất</th><th>Tổng giá</th><th>Tổng phí đổi</th><th>Tổng giảm</th><th>Tổng thực thu</th></tr>
            </thead>
            <tbody>
              <tr>
                <td>{report.revenue.count}</td>
                <td>{report.revenue.totalPrice.toLocaleString("vi-VN")} VND</td>
                <td>{report.revenue.totalFee.toLocaleString("vi-VN")} VND</td>
                <td>{report.revenue.discount.toLocaleString("vi-VN")} VND</td>
                <td>{report.revenue.finalAmount.toLocaleString("vi-VN")} VND</td>
              </tr>
            </tbody>
          </table>
        </>
      )}
    </section>
  );
}
