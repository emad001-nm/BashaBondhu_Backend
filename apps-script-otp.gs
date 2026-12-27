/** BashaBondhu OTP mail relay. Deploy as a Web App that executes as the owner. */
function doPost(e) {
  try {
    const input = JSON.parse((e && e.postData && e.postData.contents) || "{}");
    const expected = PropertiesService.getScriptProperties().getProperty("OTP_SHARED_SECRET");
    if (!expected || !constantTimeEquals(String(input.secret || ""), expected)) return json({ ok: false, error: "unauthorized" });
    const to = String(input.to || "").trim();
    const code = String(input.code || "");
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(to) || !/^\d{6}$/.test(code)) return json({ ok: false, error: "invalid_request" });
    MailApp.sendEmail({
      to: to,
      subject: "BashaBondhu password recovery code",
      body: "Your BashaBondhu recovery code is " + code + ".\n\nIt expires in 10 minutes. If you did not request this, ignore this email.",
      name: "BashaBondhu"
    });
    return json({ ok: true });
  } catch (error) {
    return json({ ok: false, error: "send_failed" });
  }
}

function constantTimeEquals(a, b) {
  let mismatch = a.length ^ b.length;
  const count = Math.max(a.length, b.length);
  for (let i = 0; i < count; i++) mismatch |= (a.charCodeAt(i) || 0) ^ (b.charCodeAt(i) || 0);
  return mismatch === 0;
}

function json(value) {
  return ContentService.createTextOutput(JSON.stringify(value)).setMimeType(ContentService.MimeType.JSON);
}
