/** BashaBondhu mail relay (OTP + admin account credentials). Deploy as a Web App that executes as the owner. */
function doPost(e) {
  try {
    const input = JSON.parse((e && e.postData && e.postData.contents) || "{}");
    const expected = PropertiesService.getScriptProperties().getProperty("OTP_SHARED_SECRET");
    if (!expected || !constantTimeEquals(String(input.secret || ""), expected)) {
      return json({ ok: false, error: "unauthorized" });
    }
    const to = String(input.to || "").trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(to)) {
      return json({ ok: false, error: "invalid_recipient" });
    }

    // Mode 1: General transactional email (new admin credentials, admin password reset, etc.)
    if (input.body) {
      const subject = String(input.subject || "BashaBondhu account notification").trim().slice(0, 180);
      const body = String(input.body).slice(0, 5000);
      if (!subject || !body) return json({ ok: false, error: "invalid_request" });
      MailApp.sendEmail({
        to: to,
        subject: subject,
        body: body,
        htmlBody: input.htmlBody ? String(input.htmlBody) : buildNotificationHtml(subject, body, to),
        name: "BashaBondhu"
      });
      return json({ ok: true });
    }

    // Mode 2: 6-digit password recovery OTP
    const code = String(input.code || "");
    if (!/^\d{6}$/.test(code)) return json({ ok: false, error: "invalid_request" });
    const subject = String(input.subject || "BashaBondhu password recovery code");
    const plainText = "Your BashaBondhu password recovery code is " + code + ".\n\n"
      + "This code expires in 10 minutes. For your security, never share it with anyone.\n"
      + "If you did not request a password reset, you can safely ignore this email.\n\n"
      + "— BashaBondhu Security";

    MailApp.sendEmail({
      to: to,
      subject: subject,
      body: plainText,
      htmlBody: buildOtpHtml(code, to),
      name: "BashaBondhu"
    });
    return json({ ok: true });
  } catch (error) {
    return json({ ok: false, error: "send_failed" });
  }
}

/** GitHub / AWS style HTML template for 6-digit OTP verification emails. */
function buildOtpHtml(code, recipientEmail) {
  const safeEmail = escapeHtml(recipientEmail);
  const safeCode = escapeHtml(code);

  const innerHtml = ""
    + '<h1 style="margin:0 0 10px;font-size:22px;line-height:1.3;font-weight:700;color:#0f172a;letter-spacing:-0.02em;">'
    +   'Verify your identity'
    + '</h1>'
    + '<p style="margin:0 0 22px;font-size:14px;line-height:1.6;color:#475569;">'
    +   'We received a password reset request for <strong style="color:#0f172a;">' + safeEmail + '</strong>. '
    +   'Enter the 6-digit verification code below to continue.'
    + '</p>'

    // Crisp monospace OTP code panel (easy single-click select & copy in Gmail)
    + '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="margin:0 0 22px;">'
    +   '<tr>'
    +     '<td align="center" style="background-color:#f8fafc;border:1px solid #d0d7de;border-radius:10px;padding:24px 16px;">'
    +       '<div style="font-size:11px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#64748b;margin-bottom:10px;">'
    +         'One-time verification code'
    +       '</div>'
    +       '<div style="font-family:SFMono-Regular,Menlo,Monaco,Consolas,\'Liberation Mono\',monospace;font-size:36px;line-height:1;font-weight:700;letter-spacing:10px;color:#0b1929;padding-left:10px;">'
    +         safeCode
    +       '</div>'
    +       '<div style="display:inline-block;margin-top:14px;padding:4px 10px;border-radius:999px;background-color:#e6f4f1;border:1px solid #b8dfd8;font-size:12px;font-weight:600;color:#0b7a70;">'
    +         'Expires in 10 minutes'
    +       '</div>'
    +     '</td>'
    +   '</tr>'
    + '</table>'

    // Security callout box (AWS / GitHub style left accent bar)
    + '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="margin:0 0 18px;">'
    +   '<tr>'
    +     '<td style="background-color:#f6f8fa;border-left:3px solid #0b7a70;border-radius:0 6px 6px 0;padding:12px 14px;font-size:12.5px;line-height:1.55;color:#475569;">'
    +       '<strong style="color:#0f172a;">Security notice:</strong> BashaBondhu will never call, text, or email asking you to share this code. Do not forward it to anyone.'
    +     '</td>'
    +   '</tr>'
    + '</table>'

    + '<p style="margin:0;font-size:13px;line-height:1.6;color:#64748b;">'
    +   'If you did not request a password reset, no action is needed and your account remains secure.'
    + '</p>';

  return wrapEmailShell(
    "Your BashaBondhu verification code is " + safeCode + " (valid for 10 minutes).",
    "SECURITY VERIFICATION",
    innerHtml,
    recipientEmail
  );
}

/** GitHub / AWS style HTML template for admin-created credentials & password reset notices. */
function buildNotificationHtml(subject, plainBody, recipientEmail) {
  const safeTitle = escapeHtml(subject);
  const lines = String(plainBody).split(/\r?\n/);
  const detailRows = [];
  const paragraphs = [];

  for (let i = 0; i < lines.length; i++) {
    const trimmed = lines[i].trim();
    if (!trimmed) continue;
    const match = trimmed.match(/^(Name|Email|Temporary Password|New Temporary Password|Role):\s*(.+)$/i);
    if (match) {
      const label = escapeHtml(match[1]);
      const val = escapeHtml(match[2]);
      const isPassword = /password/i.test(match[1]);
      detailRows.push(
        '<tr>'
        + '<td style="padding:10px 14px;border-bottom:1px solid #e2e8f0;font-size:12.5px;font-weight:600;color:#64748b;width:40%;vertical-align:top;">' + label + '</td>'
        + '<td style="padding:10px 14px;border-bottom:1px solid #e2e8f0;font-size:13.5px;color:#0f172a;word-break:break-all;'
        +   (isPassword ? 'font-family:SFMono-Regular,Menlo,Monaco,Consolas,monospace;font-weight:700;background-color:#f0fdfa;color:#0b5e56;' : 'font-weight:500;')
        + '">' + val + '</td>'
        + '</tr>'
      );
    } else if (/^Login details:$/i.test(trimmed)) {
      continue;
    } else if (/^[—-]+\s*BashaBondhu/i.test(trimmed)) {
      continue;
    } else {
      paragraphs.push('<p style="margin:0 0 12px;font-size:14px;line-height:1.6;color:#475569;">' + escapeHtml(trimmed) + '</p>');
    }
  }

  let innerHtml = '<h1 style="margin:0 0 14px;font-size:21px;line-height:1.3;font-weight:700;color:#0f172a;letter-spacing:-0.02em;">' + safeTitle + '</h1>';
  innerHtml += paragraphs.slice(0, 2).join("");

  if (detailRows.length > 0) {
    innerHtml += '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="margin:18px 0 20px;border:1px solid #d0d7de;border-radius:10px;overflow:hidden;border-collapse:separate;background-color:#f8fafc;">'
      + '<tr><td colspan="2" style="padding:9px 14px;background-color:#0b1929;color:#ffffff;font-size:11px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;">Account Credentials</td></tr>'
      + detailRows.join("")
      + '</table>';
  }

  if (paragraphs.length > 2) {
    innerHtml += paragraphs.slice(2).join("");
  }

  innerHtml += '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="margin:18px 0 0;">'
    + '<tr>'
    +   '<td style="background-color:#f6f8fa;border-left:3px solid #0b7a70;border-radius:0 6px 6px 0;padding:12px 14px;font-size:12.5px;line-height:1.55;color:#475569;">'
    +     '<strong style="color:#0f172a;">Security tip:</strong> Please sign in and update your temporary password from Account Settings right away.'
    +   '</td>'
    + '</tr>'
    + '</table>';

  return wrapEmailShell(subject, "ACCOUNT NOTICE", innerHtml, recipientEmail);
}

/** Shared responsive table shell matching BashaBondhu Navy (#0b1929) & Teal (#0b7a70). */
function wrapEmailShell(preheader, badgeText, innerHtml, recipientEmail) {
  const year = new Date().getFullYear();
  const safePreheader = escapeHtml(preheader);
  const safeBadge = escapeHtml(badgeText);
  const safeRecipient = escapeHtml(recipientEmail);

  return '<!doctype html>'
    + '<html lang="en">'
    + '<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>BashaBondhu</title></head>'
    + '<body style="margin:0;padding:0;background-color:#f3f5f8;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',Roboto,Helvetica,Arial,sans-serif;color:#0f172a;">'
    // Hidden inbox preview text
    + '<div style="display:none;max-height:0;overflow:hidden;opacity:0;mso-hide:all;">' + safePreheader + '</div>'
    + '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="background-color:#f3f5f8;padding:32px 14px;">'
    +   '<tr>'
    +     '<td align="center">'
    +       '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="max-width:560px;margin:0 auto;">'

    // Top brand header bar (above the card, GitHub/AWS feel)
    +         '<tr>'
    +           '<td style="padding:0 4px 16px;">'
    +             '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0">'
    +               '<tr>'
    +                 '<td valign="middle">'
    +                   '<table role="presentation" cellspacing="0" cellpadding="0" border="0"><tr>'
    +                     '<td style="width:32px;height:32px;background-color:#0b1929;border-radius:8px;text-align:center;vertical-align:middle;font-family:Georgia,serif;font-size:19px;font-weight:700;color:#ffffff;">B</td>'
    +                     '<td style="padding-left:10px;font-size:18px;font-weight:700;letter-spacing:-0.02em;color:#0b1929;">Basha<span style="color:#0b7a70;">Bondhu</span></td>'
    +                   '</tr></table>'
    +                 '</td>'
    +                 '<td align="right" valign="middle">'
    +                   '<span style="display:inline-block;padding:4px 9px;border:1px solid #d0d7de;border-radius:6px;background-color:#ffffff;font-size:10px;font-weight:700;letter-spacing:0.06em;color:#475569;">' + safeBadge + '</span>'
    +                 '</td>'
    +               '</tr>'
    +             '</table>'
    +           '</td>'
    +         '</tr>'

    // Main white card with crisp 3px teal accent top border
    +         '<tr>'
    +           '<td style="background-color:#ffffff;border:1px solid #d8dee4;border-top:3px solid #0b7a70;border-radius:10px;padding:30px 28px;box-shadow:0 1px 3px rgba(15,23,42,0.05);">'
    +             innerHtml
    +           '</td>'
    +         '</tr>'

    // Quiet executive footer
    +         '<tr>'
    +           '<td style="padding:18px 8px 0;text-align:center;font-size:11.5px;line-height:1.55;color:#64748b;">'
    +             '<p style="margin:0 0 4px;">This automated security email was sent to <span style="color:#334155;">' + safeRecipient + '</span> by BashaBondhu.</p>'
    +             '<p style="margin:0;">&copy; ' + year + ' BashaBondhu &middot; Reliable Home Services Across Bangladesh</p>'
    +           '</td>'
    +         '</tr>'

    +       '</table>'
    +     '</td>'
    +   '</tr>'
    + '</table>'
    + '</body></html>';
}

function escapeHtml(value) {
  return String(value == null ? "" : value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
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
