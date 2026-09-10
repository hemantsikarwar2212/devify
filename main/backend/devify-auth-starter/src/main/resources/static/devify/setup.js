document.addEventListener('DOMContentLoaded', () => {
  // Tabs Navigation
  const tabBtns = document.querySelectorAll('.tab-btn');
  const tabPanels = document.querySelectorAll('.tab-panel');
  const tabNames = ['tab-general', 'tab-database', 'tab-security', 'tab-oauth', 'tab-mail', 'tab-export'];

  function switchTab(targetTabId) {
    tabBtns.forEach(b => {
      if (b.getAttribute('data-tab') === targetTabId) {
        b.classList.add('active');
      } else {
        b.classList.remove('active');
      }
    });

    tabPanels.forEach(p => {
      if (p.id === targetTabId) {
        p.classList.add('active');
      } else {
        p.classList.remove('active');
      }
    });

    if (targetTabId === 'tab-export') {
      updateEnvPreview();
    }
  }

  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-tab');
      switchTab(target);
    });
  });

  // Hero Quick Switcher Chips
  document.querySelectorAll('.matrix-chip[data-jump]').forEach(chip => {
    chip.addEventListener('click', () => {
      const target = chip.getAttribute('data-jump');
      switchTab(target);
    });
  });

  // Dynamic Chip Status Updater
  function refreshHeroChips() {
    const dbPreset = document.getElementById('dbPreset');
    const chipDb = document.getElementById('chipDb');
    if (chipDb && dbPreset) {
      chipDb.textContent = dbPreset.value === 'postgres' ? 'PostgreSQL' : dbPreset.value === 'mysql' ? 'MySQL' : 'H2 In-Memory';
    }

    const jwtAccess = document.getElementById('jwtAccess');
    const chipJwt = document.getElementById('chipJwt');
    if (chipJwt && jwtAccess) {
      chipJwt.textContent = `HMAC-256 (${jwtAccess.value || '15m'})`;
    }

    const oauthEnabled = document.getElementById('oauthEnabled');
    const chipOauth = document.getElementById('chipOauth');
    if (chipOauth && oauthEnabled) {
      chipOauth.textContent = oauthEnabled.checked ? 'Active' : 'Disabled';
    }

    const mailPreset = document.getElementById('mailPreset');
    const chipMail = document.getElementById('chipMail');
    if (chipMail && mailPreset) {
      chipMail.textContent = mailPreset.value === 'mailpit' ? 'Mailpit (1025)' : mailPreset.value === 'gmail' ? 'Gmail SMTP' : 'SendGrid';
    }
  }

  // Keyboard Shortcuts: 1-6 for Tabs, Cmd+S / Ctrl+S to Save
  document.addEventListener('keydown', (e) => {
    const activeEl = document.activeElement;
    const isInput = activeEl && (activeEl.tagName === 'INPUT' || activeEl.tagName === 'SELECT' || activeEl.tagName === 'TEXTAREA');

    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
      e.preventDefault();
      const saveBtn = document.getElementById('btnSaveEnv');
      if (saveBtn) saveBtn.click();
      return;
    }

    if (!isInput && !e.ctrlKey && !e.metaKey && !e.altKey) {
      const num = parseInt(e.key, 10);
      if (num >= 1 && num <= tabNames.length) {
        switchTab(tabNames[num - 1]);
      }
    }
  });

  // Load Initial Status from Starter API
  fetch('/devify/api/status')
    .then(res => res.json())
    .then(data => {
      if (data.database && data.database.url) {
        document.getElementById('dbUrl').value = data.database.url;
      }
      if (data.mail) {
        if (data.mail.host) document.getElementById('mailHost').value = data.mail.host;
        if (data.mail.port) document.getElementById('mailPort').value = data.mail.port;
        if (data.mail.from) document.getElementById('mailFrom').value = data.mail.from;
      }
      if (data.appName) {
        document.getElementById('appName').value = data.appName;
      }
      refreshHeroChips();
      updateEnvPreview();
    })
    .catch(() => {
      refreshHeroChips();
      updateEnvPreview();
    });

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
      refreshHeroChips();
      updateEnvPreview();
    });
  }

  // Test DB Connection
  const btnTestDb = document.getElementById('btnTestDb');
  const dbStatus = document.getElementById('dbStatus');
  if (btnTestDb) {
    btnTestDb.addEventListener('click', async () => {
      btnTestDb.disabled = true;
      const originalHtml = btnTestDb.innerHTML;
      btnTestDb.innerHTML = `<span>Connecting...</span>`;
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
          dbStatus.textContent = 'Connection established successfully: ' + data.message;
        } else {
          dbStatus.className = 'status-card error';
          dbStatus.textContent = 'Connection failed: ' + (data.error || 'Check credentials or database host.');
        }
      } catch (err) {
        dbStatus.style.display = 'flex';
        dbStatus.className = 'status-card error';
        dbStatus.textContent = 'Network or endpoint error: ' + err.message;
      } finally {
        btnTestDb.disabled = false;
        btnTestDb.innerHTML = originalHtml;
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
          showToast('New 256-bit secure key generated');
          updateEnvPreview();
        }
      } catch {
        const arr = new Uint8Array(32);
        window.crypto.getRandomValues(arr);
        const secret = btoa(String.fromCharCode.apply(null, arr)).replace(/=/g, '');
        document.getElementById('jwtSecret').value = secret;
        showToast('New 256-bit secure key generated');
        updateEnvPreview();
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
      refreshHeroChips();
      updateEnvPreview();
    });
  }

  // Test Email Dispatch
  const btnTestMail = document.getElementById('btnTestMail');
  const mailStatus = document.getElementById('mailStatus');
  if (btnTestMail) {
    btnTestMail.addEventListener('click', async () => {
      const to = document.getElementById('testMailTo').value;
      if (!to) {
        showToast('Please specify a recipient email address');
        return;
      }
      btnTestMail.disabled = true;
      const originalHtml = btnTestMail.innerHTML;
      btnTestMail.innerHTML = `<span>Sending...</span>`;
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
          mailStatus.textContent = 'Verification email dispatched: ' + data.message;
        } else {
          mailStatus.className = 'status-card error';
          mailStatus.textContent = 'Mail dispatch failed: ' + (data.error || 'Verify SMTP host and credentials.');
        }
      } catch (err) {
        mailStatus.style.display = 'flex';
        mailStatus.className = 'status-card error';
        mailStatus.textContent = 'Dispatch error: ' + err.message;
      } finally {
        btnTestMail.disabled = false;
        btnTestMail.innerHTML = originalHtml;
      }
    });
  }

  // Form Value Extraction & .env Building
  function generateEnvContent() {
    const appName = document.getElementById('appName')?.value || 'Devify';
    const port = document.getElementById('serverPort')?.value || '8080';
    const appUrl = document.getElementById('appUrl')?.value || 'http://localhost:8080';
    const frontendUrl = document.getElementById('frontendUrl')?.value || 'http://localhost:5173';

    const dbUrl = document.getElementById('dbUrl')?.value || 'jdbc:postgresql://localhost:5432/devify';
    const dbUser = document.getElementById('dbUsername')?.value || 'postgres';
    const dbPass = document.getElementById('dbPassword')?.value || '';

    const jwtSecret = document.getElementById('jwtSecret')?.value || 'devifyDefaultJwtSecretKeyMustBe32CharsOrLonger!';
    const jwtAccess = document.getElementById('jwtAccess')?.value || '15m';
    const jwtRefresh = document.getElementById('jwtRefresh')?.value || '15d';

    const mailHost = document.getElementById('mailHost')?.value || 'smtp.gmail.com';
    const mailPort = document.getElementById('mailPort')?.value || '587';
    const mailUser = document.getElementById('mailUsername')?.value || '';
    const mailPass = document.getElementById('mailPassword')?.value || '';
    const mailFrom = document.getElementById('mailFrom')?.value || 'noreply@devify.com';

    const oauthEnabled = document.getElementById('oauthEnabled')?.checked ?? true;
    const googleEnabled = document.getElementById('googleEnabled')?.checked ?? false;
    const googleId = document.getElementById('googleClientId')?.value || '';
    const googleSecret = document.getElementById('googleClientSecret')?.value || '';

    const githubEnabled = document.getElementById('githubEnabled')?.checked ?? false;
    const githubId = document.getElementById('githubClientId')?.value || '';
    const githubSecret = document.getElementById('githubClientSecret')?.value || '';

    const logProvider = document.getElementById('logProvider')?.value || 'stdout';
    const logUrl = document.getElementById('logUrl')?.value || '';
    const logToken = document.getElementById('logToken')?.value || '';

    return `# ==============================================================================
# DEVIFY ENVIRONMENT SPECIFICATION (.env)
# Generated via Devify Starter Console
# ==============================================================================

PORT=${port}
DEVIFY_NAME=${appName}
APP_BASE_URL=${appUrl}
APP_FRONTEND_URL=${frontendUrl}

# Relational Data Store
DB_URL=${dbUrl}
DB_USERNAME=${dbUser}
DB_PASSWORD=${dbPass}

# Cryptographic Token Management
JWT_SECRET=${jwtSecret}
JWT_ISSUER=${appName}
JWT_ACCESS_EXPIRATION=${jwtAccess}
JWT_REFRESH_EXPIRATION=${jwtRefresh}

# SMTP Transport & Verification
MAIL_HOST=${mailHost}
MAIL_PORT=${mailPort}
MAIL_USERNAME=${mailUser}
MAIL_PASSWORD=${mailPass}
MAIL_FROM=${mailFrom}

# Federated Identity (OAuth2)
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

# Observability & Audit Logs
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

  // Live Sync on every input/change across forms
  document.querySelectorAll('input, select').forEach(el => {
    el.addEventListener('input', () => {
      refreshHeroChips();
      updateEnvPreview();
    });
    el.addEventListener('change', () => {
      refreshHeroChips();
      updateEnvPreview();
    });
  });

  // Copy .env
  const btnCopyEnv = document.getElementById('btnCopyEnv');
  if (btnCopyEnv) {
    btnCopyEnv.addEventListener('click', () => {
      const content = generateEnvContent();
      navigator.clipboard.writeText(content).then(() => {
        showToast('Environment specification copied to clipboard');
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
      showToast('Downloaded .env configuration');
    });
  }

  // Save .env to Project
  const btnSaveEnv = document.getElementById('btnSaveEnv');
  if (btnSaveEnv) {
    btnSaveEnv.addEventListener('click', async () => {
      const content = generateEnvContent();
      btnSaveEnv.disabled = true;
      const originalHtml = btnSaveEnv.innerHTML;
      btnSaveEnv.innerHTML = `<span>Saving...</span>`;

      try {
        const res = await fetch('/devify/api/save-env', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ content: content })
        });
        const data = await res.json();
        if (data.success) {
          showToast('Configuration written to project root (.env)');
        } else {
          showToast('Failed to save .env: ' + (data.error || 'Permission error'));
        }
      } catch (err) {
        showToast('Save failed: ' + err.message);
      } finally {
        btnSaveEnv.disabled = false;
        btnSaveEnv.innerHTML = originalHtml;
      }
    });
  }

  function showToast(msg) {
    const toast = document.getElementById('toast');
    if (toast) {
      toast.textContent = msg;
      toast.style.display = 'block';
      setTimeout(() => { toast.style.display = 'none'; }, 3200);
    }
  }
});
