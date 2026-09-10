document.addEventListener('DOMContentLoaded', () => {
  let currentStep = 1;
  const totalSteps = 6;
  const stepPanels = [
    'tab-general',
    'tab-database',
    'tab-security',
    'tab-oauth',
    'tab-mail',
    'tab-export'
  ];

  const checkmarkSvg = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>`;

  // Update Stepper Badges and Active View
  function goToStep(step) {
    if (step < 1) step = 1;
    if (step > totalSteps) step = totalSteps;
    currentStep = step;

    // Update Sidebar Badges and Active Classes
    document.querySelectorAll('.step-item').forEach((item, idx) => {
      const stepIdx = idx + 1;
      const badge = document.getElementById(`badge-${stepIdx}`);
      
      item.classList.remove('active', 'completed');
      if (badge) {
        badge.className = 'step-badge';
      }

      if (stepIdx < currentStep) {
        item.classList.add('completed');
        if (badge) {
          badge.classList.add('completed');
          badge.innerHTML = checkmarkSvg;
        }
      } else if (stepIdx === currentStep) {
        item.classList.add('active');
        if (badge) {
          badge.classList.add('active');
          badge.textContent = stepIdx;
        }
      } else {
        if (badge) {
          badge.classList.add('pending');
          badge.textContent = stepIdx;
        }
      }
    });

    // Show Active Tab Panel
    document.querySelectorAll('.tab-panel').forEach((panel, idx) => {
      if (idx + 1 === currentStep) {
        panel.classList.add('active');
      } else {
        panel.classList.remove('active');
      }
    });

    // Update Bottom Buttons
    const btnPrev = document.getElementById('btnPrevStep');
    const btnNext = document.getElementById('btnNextStep');
    const exportGroup = document.getElementById('exportActionGroup');

    if (btnPrev) {
      btnPrev.style.visibility = currentStep === 1 ? 'hidden' : 'visible';
    }

    if (currentStep === totalSteps) {
      if (btnNext) btnNext.style.display = 'none';
      if (exportGroup) exportGroup.style.display = 'flex';
      updateEnvPreview();
    } else {
      if (btnNext) {
        btnNext.style.display = 'inline-flex';
        btnNext.textContent = 'Next step';
      }
      if (exportGroup) exportGroup.style.display = 'none';
    }
  }

  // Bind Sidebar Step Item Clicks
  document.querySelectorAll('.step-item').forEach(item => {
    item.addEventListener('click', () => {
      const stepNum = parseInt(item.getAttribute('data-step'), 10);
      if (stepNum) goToStep(stepNum);
    });
  });

  // Next / Previous Buttons
  const btnNext = document.getElementById('btnNextStep');
  if (btnNext) {
    btnNext.addEventListener('click', () => {
      goToStep(currentStep + 1);
    });
  }

  const btnPrev = document.getElementById('btnPrevStep');
  if (btnPrev) {
    btnPrev.addEventListener('click', () => {
      goToStep(currentStep - 1);
    });
  }

  // Keyboard Shortcuts: Arrow keys for Next/Prev, 1-6 for steps, Ctrl+S for Save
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
      if (num >= 1 && num <= totalSteps) {
        goToStep(num);
      }
    }
  });

  // Theme Toggle Logic
  const themeToggleBtn = document.getElementById('themeToggleBtn');
  const themeToggleIcon = document.getElementById('themeToggleIcon');
  const themeToggleLabel = document.getElementById('themeToggleLabel');

  function applyTheme(theme) {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('devify_theme', theme);
    if (theme === 'dark') {
      if (themeToggleIcon) themeToggleIcon.textContent = '☀️';
      if (themeToggleLabel) themeToggleLabel.textContent = 'Light';
    } else {
      if (themeToggleIcon) themeToggleIcon.textContent = '🌙';
      if (themeToggleLabel) themeToggleLabel.textContent = 'Dark';
    }
  }

  const savedTheme = localStorage.getItem('devify_theme') || 'light';
  applyTheme(savedTheme);

  if (themeToggleBtn) {
    themeToggleBtn.addEventListener('click', () => {
      const current = document.documentElement.getAttribute('data-theme') || 'light';
      applyTheme(current === 'light' ? 'dark' : 'light');
    });
  }

  // Live .env Modal Preview Drawer
  const modalOverlay = document.getElementById('previewModalOverlay');
  const btnOpenModal = document.getElementById('btnOpenModalPreview');
  const btnCloseModal = document.getElementById('btnCloseModalPreview');

  if (btnOpenModal && modalOverlay) {
    btnOpenModal.addEventListener('click', () => {
      const content = generateEnvContent();
      const modalCode = document.getElementById('modalEnvCode');
      if (modalCode) modalCode.textContent = content;
      modalOverlay.classList.add('open');
    });
  }

  if (btnCloseModal && modalOverlay) {
    btnCloseModal.addEventListener('click', () => {
      modalOverlay.classList.remove('open');
    });
  }

  if (modalOverlay) {
    modalOverlay.addEventListener('click', (e) => {
      if (e.target === modalOverlay) {
        modalOverlay.classList.remove('open');
      }
    });
  }

  const btnModalCopy = document.getElementById('btnModalCopyEnv');
  if (btnModalCopy) {
    btnModalCopy.addEventListener('click', () => {
      const content = generateEnvContent();
      navigator.clipboard.writeText(content).then(() => {
        showToast('Environment specification copied to clipboard');
      });
    });
  }

  const btnModalDownload = document.getElementById('btnModalDownloadEnv');
  if (btnModalDownload) {
    btnModalDownload.addEventListener('click', () => {
      triggerDownload(generateEnvContent());
    });
  }

  // Load Initial Status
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
      updateEnvPreview();
    })
    .catch(() => updateEnvPreview());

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
      updateEnvPreview();
    });
  }

  // Test DB Connection
  const btnTestDb = document.getElementById('btnTestDb');
  const dbStatus = document.getElementById('dbStatus');
  if (btnTestDb) {
    btnTestDb.addEventListener('click', async () => {
      btnTestDb.disabled = true;
      const originalText = btnTestDb.innerHTML;
      btnTestDb.innerHTML = `<span>Testing...</span>`;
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
          dbStatus.textContent = 'Connection verified: ' + data.message;
        } else {
          dbStatus.className = 'status-card error';
          dbStatus.textContent = 'Connection failed: ' + (data.error || 'Check database connection.');
        }
      } catch (err) {
        dbStatus.style.display = 'flex';
        dbStatus.className = 'status-card error';
        dbStatus.textContent = 'Error: ' + err.message;
      } finally {
        btnTestDb.disabled = false;
        btnTestDb.innerHTML = originalText;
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
          showToast('256-bit secure key generated');
          updateEnvPreview();
        }
      } catch {
        const arr = new Uint8Array(32);
        window.crypto.getRandomValues(arr);
        const secret = btoa(String.fromCharCode.apply(null, arr)).replace(/=/g, '');
        document.getElementById('jwtSecret').value = secret;
        showToast('256-bit secure key generated');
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
        showToast('Please specify a recipient email');
        return;
      }
      btnTestMail.disabled = true;
      const originalText = btnTestMail.innerHTML;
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
          mailStatus.textContent = 'Email dispatched: ' + data.message;
        } else {
          mailStatus.className = 'status-card error';
          mailStatus.textContent = 'Failed: ' + (data.error || 'Check SMTP configuration.');
        }
      } catch (err) {
        mailStatus.style.display = 'flex';
        mailStatus.className = 'status-card error';
        mailStatus.textContent = 'Error: ' + err.message;
      } finally {
        btnTestMail.disabled = false;
        btnTestMail.innerHTML = originalText;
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
# Generated via Devify Setup Console
# ==============================================================================

PORT=${port}
DEVIFY_NAME=${appName}
APP_BASE_URL=${appUrl}
APP_FRONTEND_URL=${frontendUrl}

# Relational Persistence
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
      const content = generateEnvContent();
      preview.textContent = content;
      const lineCount = content.split('\n').length;
      const lineLabel = document.getElementById('envLineCount');
      if (lineLabel) lineLabel.textContent = `${lineCount} lines`;
    }
  }

  // Real-Time Form Listener
  document.querySelectorAll('input, select').forEach(el => {
    el.addEventListener('input', updateEnvPreview);
    el.addEventListener('change', updateEnvPreview);
  });

  // Copy .env
  const btnCopyEnv = document.getElementById('btnCopyEnv');
  if (btnCopyEnv) {
    btnCopyEnv.addEventListener('click', () => {
      const content = generateEnvContent();
      navigator.clipboard.writeText(content).then(() => {
        showToast('Environment specification copied');
      });
    });
  }

  function triggerDownload(content) {
    const blob = new Blob([content], { type: 'text/plain' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = '.env';
    a.click();
    showToast('Downloaded .env file');
  }

  // Download .env
  const btnDownloadEnv = document.getElementById('btnDownloadEnv');
  if (btnDownloadEnv) {
    btnDownloadEnv.addEventListener('click', () => {
      triggerDownload(generateEnvContent());
    });
  }

  // Save .env to Project
  const btnSaveEnv = document.getElementById('btnSaveEnv');
  if (btnSaveEnv) {
    btnSaveEnv.addEventListener('click', async () => {
      const content = generateEnvContent();
      btnSaveEnv.disabled = true;
      const originalText = btnSaveEnv.innerHTML;
      btnSaveEnv.innerHTML = `<span>Saving...</span>`;

      try {
        const res = await fetch('/devify/api/save-env', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ content: content })
        });
        const data = await res.json();
        if (data.success) {
          showToast('Saved to project root (.env)');
        } else {
          showToast('Failed to save: ' + (data.error || 'Write error'));
        }
      } catch (err) {
        showToast('Error: ' + err.message);
      } finally {
        btnSaveEnv.disabled = false;
        btnSaveEnv.innerHTML = originalText;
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

  // Initial render on Step 1
  goToStep(1);
});
