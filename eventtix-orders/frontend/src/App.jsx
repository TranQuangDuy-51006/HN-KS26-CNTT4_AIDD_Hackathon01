import { useEffect, useState } from "react";
import {
  addTickets,
  cancelOrder,
  createOrder,
  fetchEvents,
  fetchHealth,
  fetchOrderDetail,
  fetchOrders,
  fetchRevenue,
  payOrder,
} from "./api/ordersApi";

const INITIAL_FORM = {
  eventId: "1",
  customerName: "",
  ticketType: "STANDARD",
  quantity: "1",
};

const STATUS_LABELS = {
  PENDING: "Chờ thanh toán",
  PAID: "Đã thanh toán",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [events, setEvents] = useState([]);
  const [orders, setOrders] = useState([]);
  const [paging, setPaging] = useState({ page: 1, totalPages: 0, totalItems: 0 });
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", ticketType: "", page: 1, size: 10 });
  const [banner, setBanner] = useState(null);
  const [loading, setLoading] = useState(false);
  const [selectedHistory, setSelectedHistory] = useState(null);
  const [addCounts, setAddCounts] = useState({});
  const [discountCodes, setDiscountCodes] = useState({});
  const [reportRange, setReportRange] = useState({ from: "", to: "" });
  const [report, setReport] = useState(null);

  async function refreshList(nextFilters = filters) {
    setLoading(true);
    try {
      const [healthData, ordersData] = await Promise.all([fetchHealth(), fetchOrders(nextFilters)]);
      setToday(healthData.today);
      setOrders(ordersData.orders);
      setPaging({ page: ordersData.page, totalPages: ordersData.totalPages, totalItems: ordersData.totalItems });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refreshList();
    fetchEvents()
      .then((data) => setEvents(data.events))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createOrder({ ...form, eventId: Number(form.eventId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }

    async function handleCancel(id) {
      if (!window.confirm(`Bạn có chắc muốn huỷ đơn #${id}?`)) return;
      try {
        await cancelOrder(id);
        setBanner({ type: "ok", text: `Đã huỷ đơn #${id}` });
        await refreshList();
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleAdd(id) {
      const count = Number(addCounts[id]);
      try {
        const data = await addTickets(id, count);
        setBanner({ type: "ok", text: `Đã thêm vé cho đơn #${id}; phí ${money(data.fee)}` });
        setAddCounts({ ...addCounts, [id]: "" });
        await refreshList();
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleHistory(id) {
      try {
        const data = await fetchOrderDetail(id);
        setSelectedHistory({ orderId: id, history: data.history || [] });
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handlePay(id) {
      try {
        const data = await payOrder(id, discountCodes[id]);
        setBanner({ type: "ok", text: `Đã thanh toán đơn #${id}; số tiền ${money(data.order.finalAmount)}` });
        await refreshList();
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }

    async function handleReport(event) {
      event.preventDefault();
      try {
        setReport(await fetchRevenue(reportRange.from, reportRange.to));
        setBanner({ type: "ok", text: "Đã tải báo cáo doanh thu" });
      } catch (err) {
        setBanner({ type: "err", text: err.message });
      }
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value, page: field === "page" ? value : 1 };
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <h1>EventTix</h1>
      <div className="meta">Quản lý đơn vé sự kiện · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn vé</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.eventId} onChange={(e) => setForm({ ...form, eventId: e.target.value })}>
            {events.map((item) => (
              <option key={item.id} value={item.id}>
                {item.name} ({item.eventDate})
              </option>
            ))}
          </select>
          <input
            placeholder="Tên khách"
            value={form.customerName}
            onChange={(e) => setForm({ ...form, customerName: e.target.value })}
          />
          <span />
          <select value={form.ticketType} onChange={(e) => setForm({ ...form, ticketType: e.target.value })}>
            <option value="STANDARD">STANDARD</option>
            <option value="VIP">VIP</option>
          </select>
          <label>
            Số vé <input type="number" min="1" max="6" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <select value={filters.ticketType} onChange={(e) => changeFilter("ticketType", e.target.value)}>
            <option value="">Tất cả loại vé</option>
            <option value="STANDARD">STANDARD</option>
            <option value="VIP">VIP</option>
          </select>
          <label>
            Số đơn mỗi trang{" "}
            <select value={filters.size} onChange={(e) => changeFilter("size", Number(e.target.value))}>
              <option value={5}>5</option>
              <option value={10}>10</option>
              <option value={20}>20</option>
            </select>
          </label>
        </div>
        {loading && <div className="loading">Đang tải dữ liệu...</div>}
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Sự kiện</th><th>Ngày</th><th>Khách</th><th>Loại vé</th><th>Số vé</th><th>Tạm tính</th><th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{order.id}</td>
                <td>{order.event?.name}</td>
                <td>{order.event?.eventDate}</td>
                <td>{order.customerName}</td>
                <td>{order.ticketType}</td>
                <td>{order.quantity}</td>
                <td>{money(order.ticketAmount + order.addedFee)}</td>
                <td>{STATUS_LABELS[order.status] || order.status}</td>
                <td className="actions">
                  {order.status === "PENDING" && (
                    <>
                      <button className="secondary" onClick={() => handleCancel(order.id)}>Huỷ</button>
                      <input
                        className="tiny-input"
                        type="number"
                        min="1"
                        max="6"
                        placeholder="Thêm vé"
                        value={addCounts[order.id] || ""}
                        onChange={(e) => setAddCounts({ ...addCounts, [order.id]: e.target.value })}
                      />
                      <button onClick={() => handleAdd(order.id)}>Thêm</button>
                      <input
                        className="tiny-input"
                        placeholder="Mã TIX10"
                        value={discountCodes[order.id] || ""}
                        onChange={(e) => setDiscountCodes({ ...discountCodes, [order.id]: e.target.value })}
                      />
                      <button onClick={() => handlePay(order.id)}>Thanh toán</button>
                    </>
                  )}
                  {order.status === "PAID" && order.event?.rescheduled && (
                    <button className="secondary" onClick={() => handleCancel(order.id)}>Hoàn & huỷ</button>
                  )}
                  <button className="secondary" onClick={() => handleHistory(order.id)}>Lịch sử</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        <div className="filter-row pager">
          <button className="secondary" disabled={paging.page <= 1} onClick={() => changeFilter("page", paging.page - 1)}>
            Trang trước
          </button>
          <span>
            Trang {paging.page}/{paging.totalPages} · {paging.totalItems} đơn
          </span>
          <button className="secondary" disabled={paging.page >= paging.totalPages} onClick={() => changeFilter("page", paging.page + 1)}>
            Trang sau
          </button>
        </div>
      </div>

      {selectedHistory && (
        <div className="card">
          <h3>Lịch sử thêm vé - đơn #{selectedHistory.orderId}</h3>
          {selectedHistory.history.length === 0 ? (
            <p>Chưa có lần thêm vé.</p>
          ) : (
            <table>
              <thead>
                <tr><th>Ngày</th><th>Số cũ</th><th>Số mới</th><th>Đã thêm</th><th>Phí</th></tr>
              </thead>
              <tbody>
                {selectedHistory.history.map((item) => (
                  <tr key={item.id}>
                    <td>{item.addedDate}</td>
                    <td>{item.previousQuantity}</td>
                    <td>{item.newQuantity}</td>
                    <td>{item.addedTickets}</td>
                    <td>{money(item.fee)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo doanh thu</h3>
        <form className="filter-row" onSubmit={handleReport}>
          <label>Từ <input type="date" value={reportRange.from} onChange={(e) => setReportRange({ ...reportRange, from: e.target.value })} /></label>
          <label>Đến <input type="date" value={reportRange.to} onChange={(e) => setReportRange({ ...reportRange, to: e.target.value })} /></label>
          <button type="submit">Xem báo cáo</button>
        </form>
        {report && (
          <div className="report-grid">
            <div><span>Tổng đơn</span><strong>{report.totalOrders}</strong></div>
            <div><span>Đơn giảm giá</span><strong>{report.discountedOrders}</strong></div>
            <div><span>Tỷ lệ giảm giá</span><strong>{report.discountRate}%</strong></div>
            <div><span>Tổng doanh thu</span><strong>{money(report.totalRevenue)}</strong></div>
          </div>
        )}
      </div>
    </div>
  );
}
