// Run once against a fresh disposable init.sql database. Changes session data.
import assert from "node:assert/strict";
async function check(path, status = 200, body, expected = {}) {
  const method = body === undefined ? "GET" : "POST";
  const response = await fetch(
    `http://localhost:${process.env.SERVER_PORT || 8080}/api/sessions` + path,
    {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    },
  );
  const data = await response.json();
  const result = data.sessions
    ? { ids: data.sessions.map((s) => s.id) }
    : { ...data };
  if (data.session) {
    const { student, tutor, ...fields } = data.session;
    result.session = fields;
  }
  console.log(
    method + " /api/sessions" + path,
    JSON.stringify(body) ?? "",
    "→",
    response.status,
    JSON.stringify(result),
  );
  assert.equal(response.status, status);
  if (status >= 400) {
    assert.deepEqual(Object.keys(data), ["error"]);
    assert.ok(data.error);
  }
  for (const [key, value] of Object.entries(expected))
    assert.deepEqual(result[key] ?? result.session?.[key], value);
  return data;
}
console.log("## 2. Thứ tự, lọc và xác nhận");
const all = await check("");
assert.deepEqual(
  all.sessions.filter((s) => s.sessionDate === "2026-12-23").map((s) => s.id),
  [1, 3, 2],
);
await check("?status=PENDING", 200, undefined, {
  ids: [20, 18, 7, 21, 4, 3, 2, 19],
});
await check("?studentId=3", 200, undefined, { ids: [7, 3, 11, 19, 15] });
await check("?studentId=3&status=PENDING", 200, undefined, { ids: [7, 3, 19] });
for (const id of ["0", "x", "1.5", ""]) await check("?studentId=" + id, 400);
await check("?studentId=999", 404);
await check("/3/confirm", 200, {}, { status: "CONFIRMED" });
for (const id of [3, 19, 9, 999])
  await check("/" + id + "/confirm", id === 999 ? 404 : 409, {});
console.log("## 3. Thêm giờ và lịch sử");
const extend = (id, extraHours, status, expected) =>
  check("/" + id + "/extend", status, { extraHours }, expected);
for (const hours of [0, 3, 1.5, "a", undefined]) await extend(4, hours, 400);
for (const id of [5, 7, 20, 9, 19, 11, 999])
  await extend(id, 1, id === 999 ? 404 : 409);
await extend(4, 2, 200, { fee: 320000, hours: 4, price: 320000 });
await extend(8, 2, 200, { fee: 450000, endTime: "19:00" });
await extend(8, 2, 200, {
  fee: 540000,
  extensionFee: 990000,
  endTime: "21:00",
});
await extend(4, 1, 409);
await extend(6, 1, 200, { fee: 330000, endTime: "21:00" });
assert.equal((await check("/8")).history.length, 2);
console.log("## 4. Thanh toán và báo cáo");
const finish = (id, pointsUsed, status, expected, actualHours) =>
  check("/" + id + "/complete", status, { pointsUsed, actualHours }, expected);
for (const value of [-1, 1.5, "x"]) await finish(10, value, 400);
await finish(10, 41, 409);
await finish(10, 40, 200, {
  paidAmount: 460000,
  pointsEarned: 46,
  studentPoints: 46,
});
await finish(1, 121, 409);
await finish(1, 0, 400, {}, 3);
await finish(
  1,
  60,
  200,
  { paidAmount: 140000, pointsEarned: 14, studentPoints: 74 },
  1,
);
await finish(3, undefined, 200, {
  paidAmount: 250000,
  pointsEarned: 25,
  studentPoints: 25,
});
for (const id of [3, 2, 5, 999]) await finish(id, 0, id === 999 ? 404 : 409);
await extend(3, 1, 409);
await check("/3/confirm", 409, {});
await check("/report?from=2026-12-21&to=2026-12-27", 200, undefined, {
  completed: 5,
  cancelled: 1,
  cancellationRate: 17,
  revenue: 1450000,
});
await check("/report?from=2026-12-22&to=2026-12-22", 200, undefined, {
  revenue: 460000,
});
await check("/report?from=2026-12-24&to=2026-12-24", 200, undefined, {
  cancellationRate: 0,
});
for (const from of ["", "2026-02-30", "2026-12-31"])
  await check("/report?to=2026-12-23&from=" + from, 400);
await check("/report", 400);

console.log("## Kiểm tra bổ sung");
await check("/abc/confirm", 400, {});
const booking = {
  studentId: 4,
  tutorId: 2,
  sessionDate: "2027-01-04",
  startTime: "14:00",
  hours: 2,
};
await check("", 400, { ...booking, hours: 1.5 });
const { session: booked } = await check("", 201, booking, {
  status: "PENDING",
  price: 320000,
});
await check("", 409, { ...booking, studentId: 3 });
await check("", 409, { ...booking, tutorId: 3 });
await check("/" + booked.id + "/confirm", 200, {}, { status: "CONFIRMED" });
await extend(booked.id, 2, 200, { hours: 4, extensionCount: 1, fee: 320000 });
await extend(booked.id, 1, 200, { hours: 5, extensionCount: 2, fee: 240000 });
await extend(booked.id, 1, 409);
const saved = await check("/" + booked.id, 200, undefined, {
  hours: 5,
  extensionFee: 560000,
  extensionCount: 2,
});
assert.deepEqual(
  saved.history.map((h) => [
    h.oldEndTime,
    h.newEndTime,
    h.extraHours,
    h.fee,
    h.createdDate,
  ]),
  [
    ["16:00", "18:00", 2, 320000, "2026-12-23"],
    ["18:00", "19:00", 1, 240000, "2026-12-23"],
  ],
);
await check("/10", 200, undefined, {
  status: "COMPLETED",
  pointsUsed: 40,
  paidAmount: 460000,
  completedDate: "2026-12-23",
});
