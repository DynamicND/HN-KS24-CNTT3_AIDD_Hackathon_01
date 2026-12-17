import { Fragment, useEffect, useRef, useState } from "react";
import { cancelStay, createStay, fetchHealth, fetchStays } from "./api/staysApi";
import CompleteStayPanel from "./CompleteStayPanel";
import DailyReport from "./DailyReport";
import ReschedulePanel from "./ReschedulePanel";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [banner, setBanner] = useState(null);
  const [cancellingId, setCancellingId] = useState(null);
  const [openPanel, setOpenPanel] = useState(null);
  const appliedFilters = useRef({});
  const latestListRequest = useRef(0);

  async function refreshList(filters = appliedFilters.current) {
    const request = ++latestListRequest.current;
    try {
      const [healthData, staysData] = await Promise.all([
        fetchHealth(),
        fetchStays(filters),
      ]);
      if (request !== latestListRequest.current) return;
      setToday(healthData.today);
      setStays(staysData.stays);
    } catch (err) {
      if (request === latestListRequest.current) {
        setBanner({ type: "err", text: err.message });
      }
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  function handleFilter(event) {
    event.preventDefault();
    appliedFilters.current = { status: statusFilter, petName: petNameFilter };
    refreshList();
  }

  async function handleCancel(id) {
    setCancellingId(id);
    try {
      const data = await cancelStay(id);
      setBanner({ type: "ok", text: `Đã huỷ đơn #${data.stay.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setCancellingId(null);
    }
  }

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createStay({ ...form, nights: Number(form.nights) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.stay.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCompleted(stay) {
    setBanner({
      type: "ok",
      text: `Đã hoàn tất đơn #${stay.id}. Giảm ${stay.discount.toLocaleString("vi-VN")} VND. Thực thu ${stay.finalAmount.toLocaleString("vi-VN")} VND.`,
    });
    setOpenPanel((current) => current?.id === stay.id && current.mode === "complete" ? null : current);
    await refreshList();
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && (
        <div className={`banner ${banner.type}`} role={banner.type === "err" ? "alert" : "status"}>
          {banner.text}
        </div>
      )}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <form className="filter-row" onSubmit={handleFilter}>
          <input
            aria-label="Lọc theo tên thú cưng"
            placeholder="Tên thú cưng"
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select aria-label="Trạng thái" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="submit">Lọc</button>
        </form>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Số lần đổi</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {stays.map((stay) => (
              <Fragment key={stay.id}>
                <tr>
                  <td>{stay.id}</td>
                  <td>{stay.petName}</td>
                  <td>{stay.ownerName}</td>
                  <td>{stay.kennelType}</td>
                  <td>{stay.checkInDate}</td>
                  <td>{stay.nights}</td>
                  <td>{stay.totalPrice.toLocaleString("vi-VN")}</td>
                  <td>{(stay.totalFee || 0).toLocaleString("vi-VN")}</td>
                  <td>{stay.rescheduleCount || 0}</td>
                  <td>{stay.status}</td>
                  <td>
                    {stay.status === "BOOKED" && (
                      <>
                        <button type="button" disabled={cancellingId !== null} onClick={() => handleCancel(stay.id)}>
                          {cancellingId === stay.id ? "Đang huỷ…" : "Huỷ"}
                        </button>
                        <button type="button" className="secondary" onClick={() => setOpenPanel({ id: stay.id, mode: "reschedule" })}>
                          Đổi ngày
                        </button>
                        <button type="button" className="secondary" onClick={() => setOpenPanel({ id: stay.id, mode: "complete" })}>
                          Hoàn tất
                        </button>
                      </>
                    )}
                    <button type="button" className="secondary" onClick={() => setOpenPanel({ id: stay.id, mode: "history" })}>
                      Lịch sử
                    </button>
                  </td>
                </tr>
                {openPanel?.id === stay.id && (
                  <tr>
                    <td colSpan={11}>
                      {openPanel.mode === "complete" ? (
                        <CompleteStayPanel
                          stay={stay}
                          onUpdated={handleCompleted}
                          onClose={() => setOpenPanel(null)}
                        />
                      ) : (
                        <ReschedulePanel
                          key={openPanel.mode}
                          stay={stay}
                          today={today}
                          mode={openPanel.mode}
                          onUpdated={() => refreshList()}
                          onClose={() => setOpenPanel(null)}
                        />
                      )}
                    </td>
                  </tr>
                )}
              </Fragment>
            ))}
          </tbody>
        </table>
      </div>
      <DailyReport />
    </div>
  );
}
