import { useEffect, useState, useRef } from "react";
import {
  createSession,
  fetchHealth,
  fetchSessions,
  fetchStudents,
  fetchTutors,
  sessionRequest,
} from "./api/sessionsApi";
const labels = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  COMPLETED: "Đã học xong",
  CANCELLED: "Đã hủy",
};
const money = (n) => n.toLocaleString("vi-VN") + " ₫";
const date = (d) => d.split("-").reverse().join("/");
const actions = {
  create: "Đặt buổi",
  extend: "Thêm giờ",
  complete: "Hoàn thành",
  history: "Lịch sử",
  confirm: "Xác nhận",
};

function Editor({
  mode,
  session: s,
  students,
  tutors,
  today,
  history,
  close,
  save,
}) {
  const ref = useRef();
  const [hours, setHours] = useState(s?.hours || 1);
  const [points, setPoints] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  useEffect(() => {
    ref.current.showModal();
  }, []);
  const total = s
    ? Math.floor(((s.price + s.extensionFee) * hours) / s.hours)
    : 0;
  const max = s
    ? Math.min(s.student.points, Math.floor((total * 3) / 10000))
    : 0;
  const paid = total - Number(points) * 1000;
  async function submit(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    for (const field of [
      "studentId",
      "tutorId",
      "hours",
      "extraHours",
      "actualHours",
      "pointsUsed",
    ])
      if (field in body) body[field] = Number(body[field]);
    setBusy(true);
    try {
      await save(body);
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }
  return (
    <dialog
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
    >
      <form onSubmit={submit}>
        <header>
          <h2>
            {actions[mode]} {s && "#" + s.id}
          </h2>
          <button
            type="button"
            disabled={busy}
            onClick={close}
            aria-label="Đóng"
          >
            ×
          </button>
        </header>
        {s && (
          <p>
            {s.student.name} · {date(s.sessionDate)} · {s.startTime}–{s.endTime}
          </p>
        )}
        {mode === "create" && (
          <>
            <label>
              Gia sư
              <select name="tutorId" required>
                {tutors.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name} · {t.subject} · {money(t.hourlyRate)}/giờ
                  </option>
                ))}
              </select>
            </label>
            <label>
              Học viên
              <select name="studentId" required>
                {students.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name} · {t.weeklyHourLimit} giờ/tuần
                  </option>
                ))}
              </select>
            </label>
            <label>
              Ngày học
              <input
                type="date"
                name="sessionDate"
                required
                min={today}
                defaultValue={today}
              />
            </label>
            <label>
              Giờ bắt đầu
              <select name="startTime">
                {Array.from({ length: 13 }, (_, i) => (
                  <option key={i}>{String(i + 8).padStart(2, "0")}:00</option>
                ))}
              </select>
            </label>
            <label>
              Số giờ
              <select name="hours">
                {[1, 2, 3].map((n) => (
                  <option key={n}>{n}</option>
                ))}
              </select>
            </label>
          </>
        )}
        {mode === "extend" && (
          <>
            <label>
              Giờ thêm
              <select name="extraHours">
                <option>1</option>
                <option>2</option>
              </select>
            </label>
            <p>Giá giờ {money(s.tutor.hourlyRate)}. Từ 18 giờ tính 150%.</p>
          </>
        )}
        {mode === "complete" && (
          <>
            <label>
              Giờ thực dạy (giảm nếu gia sư về sớm)
              <select
                name="actualHours"
                value={hours}
                onChange={(e) => {
                  setHours(+e.target.value);
                  setPoints("");
                }}
              >
                {Array.from({ length: s.hours }, (_, i) => (
                  <option key={i}>{i + 1}</option>
                ))}
              </select>
            </label>
            <label>
              Điểm dùng · Có {s.student.points}, tối đa {max}
              <input
                type="number"
                min="0"
                max={max}
                name="pointsUsed"
                placeholder="0"
                value={points}
                onChange={(e) => setPoints(e.target.value)}
              />
            </label>
            {points >= 0 && points <= max && (
              <strong>
                Thực trả {money(paid)} · Cộng {Math.floor(paid / 10000)} điểm
              </strong>
            )}
          </>
        )}
        {mode === "history" ? (
          <>
            <strong>
              {s.extensionCount} lần thêm · {money(s.extensionFee)}
            </strong>
            {history.map((h) => (
              <p key={h.id}>
                {date(h.createdDate)} · {h.oldEndTime} → {h.newEndTime} (+
                {h.extraHours} giờ) · {money(h.fee)}
              </p>
            ))}
            {history.length < s.extensionCount && (
              <p>Dữ liệu ban đầu chỉ có tổng phí và số lần thêm.</p>
            )}
            {!s.extensionCount && <p>Chưa thêm giờ.</p>}
          </>
        ) : (
          <button className="primary" disabled={busy}>
            {actions[mode]}
          </button>
        )}
        {error && <div role="alert">{error}</div>}
      </form>
    </dialog>
  );
}

export default function App() {
  const [today, setToday] = useState("");
  const [students, setStudents] = useState([]);
  const [tutors, setTutors] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [filters, setFilters] = useState({});
  const [range, setRange] = useState(null);
  const [report, setReport] = useState(null);
  const [editor, setEditor] = useState(null);
  const [message, setMessage] = useState("");
  const [revision, setRevision] = useState(0);
  const fail = (e) => setMessage(e.message);
  useEffect(() => {
    Promise.all([fetchHealth(), fetchTutors()])
      .then(([health, data]) => {
        setToday(health.today);
        setTutors(data.tutors);
        setRange({ from: health.today.slice(0, 8) + "01", to: health.today });
      })
      .catch(fail);
  }, []);
  useEffect(() => {
    let active = true;
    Promise.all([fetchSessions(filters), fetchStudents()])
      .then(([list, data]) => {
        if (active) {
          setSessions(list.sessions);
          setStudents(data.students);
        }
      })
      .catch(fail);
    return () => {
      active = false;
    };
  }, [filters, revision]);
  useEffect(() => {
    let active = true;
    setReport(null);
    if (range?.from && range.to && range.from <= range.to)
      sessionRequest("report?" + new URLSearchParams(range))
        .then((data) => {
          if (active) setReport(data);
        })
        .catch(fail);
    return () => {
      active = false;
    };
  }, [range, revision]);
  async function open(mode, session) {
    setMessage("");
    try {
      setEditor({
        mode,
        session,
        ...(mode === "history" ? await sessionRequest(session.id) : {}),
      });
    } catch (e) {
      fail(e);
    }
  }
  async function save(body) {
    const { mode, session } = editor;
    const result =
      mode === "create"
        ? await createSession(body)
        : await sessionRequest(session.id + "/" + mode, body);
    setEditor(null);
    setMessage(
      actions[mode] +
        " thành công · #" +
        result.session.id +
        (mode === "extend"
          ? " · Phí " + money(result.fee)
          : mode === "complete"
            ? " · Thu " +
              money(result.session.paidAmount) +
              " · Còn " +
              result.studentPoints +
              " điểm"
            : ""),
    );
    if (mode === "create") setFilters({});
    setRevision((n) => n + 1);
  }
  return (
    <main>
      <header>
        <div className="brand">
          <b>TH</b> TutorHub
        </div>
        <span>Ngày hệ thống · {today && date(today)}</span>
      </header>
      <header>
        <h1>Quản lý buổi học</h1>
        <button
          className="primary"
          disabled={!today}
          onClick={() => open("create")}
        >
          ＋ Đặt buổi
        </button>
      </header>
      <section>
        <header>
          <h2>Báo cáo buổi học</h2>
          {range && (
            <div className="controls">
              {["from", "to"].map((k) => (
                <label key={k}>
                  {k === "from" ? "Từ" : "Đến"}{" "}
                  <input
                    type="date"
                    value={range[k]}
                    onChange={(e) =>
                      setRange({ ...range, [k]: e.target.value })
                    }
                  />
                </label>
              ))}
            </div>
          )}
        </header>
        {range && (!range.from || !range.to || range.from > range.to) && (
          <div role="alert">Chọn đủ ngày và kiểm tra thứ tự.</div>
        )}
        <div className="metrics">
          {Object.entries({
            "Hoàn thành": report?.completed,
            "Đã hủy": report?.cancelled,
            "Tỷ lệ hủy": report && report.cancellationRate + "%",
            "Doanh thu": report && money(report.revenue),
          }).map(([key, value]) => (
            <div key={key}>
              {key}
              <strong>{value ?? "—"}</strong>
            </div>
          ))}
        </div>
      </section>
      {message && (
        <aside role="status">
          {message}
          <button onClick={() => setMessage("")}>×</button>
        </aside>
      )}
      <section>
        <header>
          <h2>Lịch học · {sessions.length}</h2>
          <div className="controls">
            <select
              aria-label="Lọc học viên"
              value={filters.studentId || ""}
              onChange={(e) =>
                setFilters({ ...filters, studentId: e.target.value })
              }
            >
              <option value="">Tất cả học viên</option>
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
            <select
              aria-label="Lọc trạng thái"
              value={filters.status || ""}
              onChange={(e) =>
                setFilters({ ...filters, status: e.target.value })
              }
            >
              <option value="">Tất cả trạng thái</option>
              {Object.entries(labels).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </div>
        </header>
        <div className="scroll">
          <table>
            <thead>
              <tr>
                {[
                  "Mã",
                  "Ngày và giờ",
                  "Học viên",
                  "Gia sư",
                  "Học phí",
                  "Trạng thái",
                  "Thao tác",
                ].map((k) => (
                  <th key={k}>{k}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {sessions.map((s) => {
                const pending = s.status === "PENDING",
                  confirmed = s.status === "CONFIRMED",
                  done = s.status === "COMPLETED";
                const button = (mode) => (
                  <button onClick={() => open(mode, s)}>{actions[mode]}</button>
                );
                return (
                  <tr key={s.id}>
                    <td>#{s.id}</td>
                    <td>
                      {date(s.sessionDate)}
                      <small>
                        {s.startTime} – {s.endTime}
                      </small>
                    </td>
                    <td>
                      {s.student.name}
                      <small>{s.student.points} điểm</small>
                    </td>
                    <td>
                      {s.tutor.name}
                      <small>{s.tutor.subject}</small>
                    </td>
                    <td>
                      {money(done ? s.paidAmount : s.price + s.extensionFee)}
                      <small>
                        {done
                          ? (s.actualHours ?? s.hours) +
                            "h · −" +
                            s.pointsUsed +
                            " / +" +
                            s.pointsEarned +
                            " điểm"
                          : s.hours + " giờ"}
                      </small>
                    </td>
                    <td>
                      <span className={s.status}>{labels[s.status]}</span>
                    </td>
                    <td>
                      {pending && s.sessionDate >= today && button("confirm")}
                      {(pending || confirmed) &&
                        s.sessionDate >= today &&
                        s.extensionCount < 2 &&
                        s.endTime < "21:00" &&
                        button("extend")}
                      {confirmed &&
                        s.sessionDate <= today &&
                        button("complete")}
                      {button("history")}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
          {!sessions.length && <p>Không có buổi học phù hợp.</p>}
        </div>
      </section>
      {editor && (
        <Editor
          {...editor}
          today={today}
          students={students}
          tutors={tutors}
          close={() => setEditor(null)}
          save={save}
        />
      )}
    </main>
  );
}
