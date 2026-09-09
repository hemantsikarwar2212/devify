document.addEventListener('DOMContentLoaded', () => {
  // Tabs Navigation
  const tabBtns = document.querySelectorAll('.tab-btn');
  const tabPanels = document.querySelectorAll('.tab-panel');

  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-tab');
      tabBtns.forEach(b => b.classList.remove('active'));
      tabPanels.forEach(p => p.classList.remove('active'));

      btn.classList.add('active');
      const activePanel = document.getElementById(target);
      if (activePanel) activePanel.classList.add('active');

      if (target === 'tab-export') {
        updateEnvPreview();
      }
    });
  });

  // Load Status
  fetch('/devify/api/status')
    .then(res => res.json())
    .then(data => {
      if (data.database) {
        if (data.database.url) document.getElementById('dbUrl').value = data.database.url;
      }
      if (data.mail) {
        if (data.mail.host) document.getElementById('mailHost').value = data.mail.host;
        if (data.mail.port) document.getElementById('mailPort').value = data.mail.port;
        if (data.mail.from) document.getElementById('mailFrom').value = data.mail.from;
      }
      if (data.appName) {
        document.getElementById('appName').value = data.appName;
      }
    })
    .catch(() => console.log('Using default form state'));

  // Database Dialect Presets
  const dbPreset = document.getElementById('dbPreset');
  if (dbPreset) {
    dbPreset.addEventListener('change', (e) => {
      const val = e.target.value;
      if (val === 'postgres') {
        document.getElementById('dbUrl').value = 'jdbc:postgresql://localhost:5432/devify';
        document.getElementById('dbUsername').value = 'postgres';
      } else if (val === 'mysql') {
        document.getElementById('dbUrl').value = 'jdbc:mysql://localhost:3306/devify';
        document.getElementById('dbUsername').value = 'root';
      } else if (val === 'h2') {
        document.getElementById('dbUrl').value = 'jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1';
        document.getElementById('dbUsername').value = 'sa';
        document.getElementById('dbPassword').value = '';
      }
    });
  }

  // Test DB Connection
  const btnTestDb = document.getElementById('btnTestDb');
  const dbStatus = document.getElementById('dbStatus');
  if (btnTestDb) {
    btnTestDb.addEventListener('click', async () => {
      btnTestDb.disabled = true;
      btnTestDb.innerHTML = '⏳ Testing connection...';
      dbStatus.style.display = 'none';

      try {
        const res = await fetch('/devify/api/test-db', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            url: document.getElementById('dbUrl').value,
            username: document.getElementById('dbUsername').value,
            password: document.getElementById('dbPassword').value
          })
        });
        const data = await res.json();
        dbStatus.style.display = 'flex';
        if (data.success) {
          dbStatus.className = 'status-card success';
          dbStatus.textContent = '✅ ' + data.message;
        } else {
          dbStatus.className = 'status-card error';
          dbStatus.textContent = '❌ ' + (data.error || 'Connection failed');
        }
      } catch (err) {
        dbStatus.style.display = 'flex';
        dbStatus.className = 'status-card error';
        dbStatus.textContent = '❌ ' + err.message;
      } finally {
        btnTestDb.disabled = false;
        btnTestDb.innerHTML = '🔌 Test DB Connection';
      }
    });
  }

  // Generate JWT Key
  const btnGenKey = document.getElementById('btnGenKey');
  if (btnGenKey) {
    btnGenKey.addEventListener('click', async () => {
      try {
        const res = await fetch('/devify/api/generate-key', { method: 'POST' });
        const data = await res.json();
        if (data.key) {
          document.getElementById('jwtSecret').value = data.key;
          showToast('New 256-bit secure key generated!');
        }
      } catch {
        // Fallback in-browser generator
        const arr = new Uint8Array(32);
        window.crypto.getRandomValues(arr);
        const secret = btoa(String.fromCharCode.apply(null, arr)).replace(/=/g, '');
        document.getElementById('jwtSecret').value = secret;
        showToast('New 256-bit secure key generated!');
      }
    });
  }

  // Mail Preset Selector
  const mailPreset = document.getElementById('mailPreset');
  if (mailPreset) {
    mailPreset.addEventListener('change', (e) => {
      const val = e.target.value;
      if (val === 'mailpit') {
        document.getElementById('mailHost').value = 'localhost';
        document.getElementById('mailPort').value = '1025';
        document.getElementById('mailAuth').checked = false;
        document.getElementById('mailTls').checked = false;
        document.getElementById('mailUsername').value = '';
        document.getElementById('mailPassword').value = '';
      } else if (val === 'gmail') {
        document.getElementById('mailHost').value = 'smtp.gmail.com';
        document.getElementById('mailPort').value = '587';
        document.getElementById('mailAuth').checked = true;
        document.getElementById('mailTls').checked = true;
      } else if (val === 'sendgrid') {
        document.getElementById('mailHost').value = 'smtp.sendgrid.net';
        document.getElementById('mailPort').value = '587';
        document.getElementById('mailAuth').checked = true;
        document.getElementById('mailTls').checked = true;
        document.getElementById('mailUsername').value = 'apikey';
      }
    });
  }

  // Test Email
  const btnTestMail = document.getElementById('btnTestMail');
  const mailStatus = document.getElementById('mailStatus');
  if (btnTestMail) {
    btnTestMail.addEventListener('click', async () => {
      const to = document.getElementById('testMailTo').value;
      if (!to) {
        alert('Please enter a recipient email to send test verification to.');
        return;
      }
      btnTestMail.disabled = true;
      btnTestMail.innerHTML = '⏳ Sending email...';
      mailStatus.style.display = 'none';

      try {
        const res = await fetch('/devify/api/test-mail', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            host: document.getElementById('mailHost').value,
            port: parseInt(document.getElementById('mailPort').value, 10),
            username: document.getElementById('mailUsername').value,
            password: document.getElementById('mailPassword').value,
            from: document.getElementById('mailFrom').value,
            auth: document.getElementById('mailAuth').checked,
            starttls: document.getElementById('mailTls').checked,
            to: to
          })
        });
        const data = await res.json();
        mailStatus.style.display = 'flex';
        if (data.success) {
          mailStatus.className = 'status-card success';
          mailStatus.textContent = '✅ ' + data.message;
        } else {
          mailStatus.className = 'status-card error';
          mailStatus.textContent = '❌ ' + (data.error || 'Failed to send');
        }
      } catch (err) {
        mailStatus.style.display = 'flex';
        mailStatus.className = 'status-card error';
        mailStatus.textContent = '❌ ' + err.message;
      } finally {
        btnTestMail.disabled = false;
        btnTestMail.innerHTML = '✉️ Send Test Email';
      }
    });
  }

  // Form Value Extraction & .env Building
  function generateEnvContent() {
    const appName = document.getElementById('appName').value || 'Devify';
    const port = document.getElementById('serverPort').value || '8080';
    const appUrl = document.getElementById('appUrl').value || 'http://localhost:8080';
    const frontendUrl = document.getElementById('frontendUrl').value || 'http://localhost:5173';

    const dbUrl = document.getElementById('dbUrl').value || 'jdbc:postgresql://localhost:5432/devify';
    const dbUser = document.getElementById('dbUsername').value || 'postgres';
    const dbPass = document.getElementById('dbPassword').value || '';

    const jwtSecret = document.getElementById('jwtSecret').value || 'devifyDefaultJwtSecretKeyMustBe32CharsOrLonger!';
    const jwtAccess = document.getElementById('jwtAccess').value || '15m';
    const jwtRefresh = document.getElementById('jwtRefresh').value || '15d';

    const mailHost = document.getElementById('mailHost').value || 'smtp.gmail.com';
    const mailPort = document.getElementById('mailPort').value || '587';
    const mailUser = document.getElementById('mailUsername').value || '';
    const mailPass = document.getElementById('mailPassword').value || '';
    const mailFrom = document.getElementById('mailFrom').value || 'noreply@devify.com';

    const oauthEnabled = document.getElementById('oauthEnabled').checked;
    const googleEnabled = document.getElementById('googleEnabled').checked;
    const googleId = document.getElementById('googleClientId').value || '';
    const googleSecret = document.getElementById('googleClientSecret').value || '';

    const githubEnabled = document.getElementById('githubEnabled').checked;
    const githubId = document.getElementById('githubClientId').value || '';
    const githubSecret = document.getElementById('githubClientSecret').value || '';

    const logProvider = document.getElementById('logProvider').value || 'stdout';
    const logUrl = document.getElementById('logUrl').value || '';
    const logToken = document.getElementById('logToken').value || '';

    return `# ==============================================================================
# 🚀 Devify Environment Configuration (.env)
# Generated via Devify Setup Wizard
# ==============================================================================

PORT=${port}
DEVIFY_NAME=${appName}
APP_BASE_URL=${appUrl}
APP_FRONTEND_URL=${frontendUrl}

# Database
DB_URL=${dbUrl}
DB_USERNAME=${dbUser}
DB_PASSWORD=${dbPass}

# JWT Authentication
JWT_SECRET=${jwtSecret}
JWT_ISSUER=${appName}
JWT_ACCESS_EXPIRATION=${jwtAccess}
JWT_REFRESH_EXPIRATION=${jwtRefresh}

# Email & Verification (SMTP)
MAIL_HOST=${mailHost}
MAIL_PORT=${mailPort}
MAIL_USERNAME=${mailUser}
MAIL_PASSWORD=${mailPass}
MAIL_FROM=${mailFrom}

# Federated Authentication
OAUTH2_ENABLED=${oauthEnabled}
OAUTH2_REDIRECT_URI=${frontendUrl}/oauth2/redirect

# Google OAuth2
GOOGLE_OAUTH_ENABLED=${googleEnabled}
GOOGLE_CLIENT_ID=${googleId}
GOOGLE_CLIENT_SECRET=${googleSecret}

# GitHub OAuth2
GITHUB_OAUTH_ENABLED=${githubEnabled}
GITHUB_CLIENT_ID=${githubId}
GITHUB_CLIENT_SECRET=${githubSecret}

# Observability
LOG_PROVIDER=${logProvider}
LOG_LEVEL_AUDIT=INFO
LOG_URL=${logUrl}
LOG_TOKEN=${logToken}
`;
  }

  function updateEnvPreview() {
    const preview = document.getElementById('envCode');
    if (preview) {
      preview.textContent = generateEnvContent();
    }
  }

  // Copy .env
  const btnCopyEnv = document.getElementById('btnCopyEnv');
  if (btnCopyEnv) {
    btnCopyEnv.addEventListener('click', () => {
      const content = generateEnvContent();
      navigator.clipboard.writeText(content).then(() => {
        showToast('Environment variables copied to clipboard!');
      });
    });
  }

  // Download .env
  const btnDownloadEnv = document.getElementById('btnDownloadEnv');
  if (btnDownloadEnv) {
    btnDownloadEnv.addEventListener('click', () => {
      const content = generateEnvContent();
      const blob = new Blob([content], { type: 'text/plain' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = '.env';
      a.click();
      showToast('Downloaded .env file!');
    });
  }

  // Save .env to Project
  const btnSaveEnv = document.getElementById('btnSaveEnv');
  if (btnSaveEnv) {
    btnSaveEnv.addEventListener('click', async () => {
      const content = generateEnvContent();
      btnSaveEnv.disabled = true;
      btnSaveEnv.innerHTML = '💾 Saving...';

      try {
        const res = await fetch('/devify/api/save-env', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ content: content })
        });
        const data = await res.json();
        if (data.success) {
          showToast('✅ ' + data.message);
        } else {
          alert('❌ ' + (data.error || 'Failed to save .env'));
        }
      } catch (err) {
        alert('❌ Save failed: ' + err.message);
      } finally {
        btnSaveEnv.disabled = false;
        btnSaveEnv.innerHTML = '💾 Save to Project (.env)';
      }
    });
  }

  function showToast(msg) {
    const toast = document.getElementById('toast');
    if (toast) {
      toast.textContent = msg;
      toast.style.display = 'block';
      setTimeout(() => { toast.style.display = 'none'; }, 3000);
    }
  }
});
