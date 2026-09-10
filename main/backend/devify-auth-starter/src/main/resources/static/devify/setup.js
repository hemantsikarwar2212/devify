document.addEventListener('DOMContentLoaded', () => {
  let currentStep = 1;
  const totalSteps = 6;

  const stepperItems = document.querySelectorAll('.stepper-item');
  const formSteps = document.querySelectorAll('.form-step');
  const btnPrevStep = document.getElementById('btnPrevStep');
  const btnNextStep = document.getElementById('btnNextStep');

  // Checkmark SVG Icon for completed steps
  const checkmarkSvg = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor"><polyline points="20 6 9 17 4 12"></polyline></svg>`;

  function updateStepperUI() {
    stepperItems.forEach(item => {
      const stepNum = parseInt(item.getAttribute('data-step'), 10);
      const indicator = item.querySelector('.stepper-indicator');

      item.classList.remove('active', 'completed');

      if (stepNum < currentStep) {
        item.classList.add('completed');
        indicator.innerHTML = checkmarkSvg;
      } else if (stepNum === currentStep) {
        item.classList.add('active');
        indicator.textContent = stepNum;
      } else {
        indicator.textContent = stepNum;
      }
    });

    formSteps.forEach((panel, idx) => {
      if (idx + 1 === currentStep) {
        panel.classList.add('active');
      } else {
        panel.classList.remove('active');
      }
    });

    // Navigation buttons
    btnPrevStep.disabled = (currentStep === 1);

    if (currentStep === totalSteps) {
      btnNextStep.style.display = 'none';
      updateEnvPreview();
    } else {
      btnNextStep.style.display = 'inline-flex';
      btnNextStep.textContent = (currentStep === totalSteps - 1) ? 'Review & Export' : 'Next step';
    }
  }

  // Stepper item direct clicks
  stepperItems.forEach(item => {
    item.addEventListener('click', () => {
      const stepNum = parseInt(item.getAttribute('data-step'), 10);
      currentStep = stepNum;
      updateStepperUI();
    });
  });

  // Next / Previous buttons
  if (btnNextStep) {
    btnNextStep.addEventListener('click', () => {
      if (currentStep < totalSteps) {
        currentStep++;
        updateStepperUI();
      }
    });
  }

  if (btnPrevStep) {
    btnPrevStep.addEventListener('click', () => {
      if (currentStep > 1) {
        currentStep--;
        updateStepperUI();
      }
    });
  }

  // Theme Toggle (Dark / Light)
  const btnThemeToggle = document.getElementById('btnThemeToggle');
  const themeIcon = document.getElementById('themeIcon');
  const themeText = document.getElementById('themeText');

  function applyTheme(theme) {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('devify-theme', theme);
    if (theme === 'light') {
      themeIcon.textContent = '🌙';
      themeText.textContent = 'Dark';
    } else {
      themeIcon.textContent = '☀️';
      themeText.textContent = 'Light';
    }
  }

  const savedTheme = localStorage.getItem('devify-theme') || 'dark';
  applyTheme(savedTheme);

  if (btnThemeToggle) {
    btnThemeToggle.addEventListener('click', () => {
      const activeTheme = document.documentElement.getAttribute('data-theme');
      applyTheme(activeTheme === 'light' ? 'dark' : 'light');
    });
  }

  // Modal Live Preview
  const previewModal = document.getElementById('previewModal');
  const btnLivePreview = document.getElementById('btnLivePreview');
  const btnCloseModal = document.getElementById('btnCloseModal');
  const modalEnvCode = document.getElementById('modalEnvCode');
  const btnModalCopy = document.getElementById('btnModalCopy');
  const btnModalSave = document.getElementById('btnModalSave');

  function openPreviewModal() {
    if (modalEnvCode) {
      modalEnvCode.textContent = generateEnvContent();
    }
    previewModal.classList.add('open');
  }

  function closePreviewModal() {
    previewModal.classList.remove('open');
  }

  if (btnLivePreview) btnLivePreview.addEventListener('click', openPreviewModal);
  if (btnCloseModal) btnCloseModal.addEventListener('click', closePreviewModal);

  previewModal.addEventListener('click', (e) => {
    if (e.target === previewModal) closePreviewModal();
  });

  if (btnModalCopy) {
    btnModalCopy.addEventListener('click', () => {
      const content = generateEnvContent();
      navigator.clipboard.writeText(content).then(() => {
        showToast('Environment variables copied to clipboard');
      });
    });
  }

  if (btnModalSave) {
    btnModalSave.addEventListener('click', () => {
      saveEnvToBackend();
    });
  }

  // Load Status from Starter API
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
    .catch(() => {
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
          dbStatus.className = 'status-badge success';
          dbStatus.textContent = 'Connection successful: ' + data.message;
        } else {
          dbStatus.className = 'status-badge error';
          dbStatus.textContent = 'Connection failed: ' + (data.error || 'Check credentials.');
        }
      } catch (err) {
        dbStatus.style.display = 'flex';
        dbStatus.className = 'status-badge error';
        dbStatus.textContent = 'Connection error: ' + err.message;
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
        showToast('Specify a recipient email address');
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
          mailStatus.className = 'status-badge success';
          mailStatus.textContent = 'Verification email dispatched: ' + data.message;
        } else {
          mailStatus.className = 'status-badge error';
          mailStatus.textContent = 'Dispatch failed: ' + (data.error || 'Check SMTP host.');
        }
      } catch (err) {
        mailStatus.style.display = 'flex';
        mailStatus.className = 'status-badge error';
        mailStatus.textContent = 'Dispatch error: ' + err.message;
      } finally {
        btnTestMail.disabled = false;
        btnTestMail.innerHTML = originalText;
      }
    });
  }

  // .env Content Generator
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
# Generated via Devify Setup Wizard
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

  // Live input synchronization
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
        showToast('Configuration copied to clipboard');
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

  // Save .env to Project Backend
  async function saveEnvToBackend() {
    const content = generateEnvContent();
    const btnSaveEnv = document.getElementById('btnSaveEnv');
    const originalText = btnSaveEnv ? btnSaveEnv.innerHTML : '';
    if (btnSaveEnv) {
      btnSaveEnv.disabled = true;
      btnSaveEnv.innerHTML = `<span>Saving...</span>`;
    }

    try {
      const res = await fetch('/devify/api/save-env', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ content: content })
      });
      const data = await res.json();
      if (data.success) {
        showToast('Saved directly to project root (.env)');
      } else {
        showToast('Save failed: ' + (data.error || 'Server error'));
      }
    } catch (err) {
      showToast('Save error: ' + err.message);
    } finally {
      if (btnSaveEnv) {
        btnSaveEnv.disabled = false;
        btnSaveEnv.innerHTML = originalText;
      }
    }
  }

  const btnSaveEnv = document.getElementById('btnSaveEnv');
  if (btnSaveEnv) {
    btnSaveEnv.addEventListener('click', saveEnvToBackend);
  }

  // Keyboard Shortcuts: 1-6 for steps, Ctrl+S / Cmd+S to save, Esc to close modal
  document.addEventListener('keydown', (e) => {
    const activeEl = document.activeElement;
    const isInput = activeEl && (activeEl.tagName === 'INPUT' || activeEl.tagName === 'SELECT' || activeEl.tagName === 'TEXTAREA');

    if (e.key === 'Escape') {
      closePreviewModal();
      return;
    }

    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
      e.preventDefault();
      saveEnvToBackend();
      return;
    }

    if (!isInput && !e.ctrlKey && !e.metaKey && !e.altKey) {
      const num = parseInt(e.key, 10);
      if (num >= 1 && num <= totalSteps) {
        currentStep = num;
        updateStepperUI();
      }
    }
  });

  function showToast(msg) {
    const toast = document.getElementById('toast');
    if (toast) {
      toast.textContent = msg;
      toast.style.display = 'block';
      setTimeout(() => { toast.style.display = 'none'; }, 3000);
    }
  }

  // Initial stepper render
  updateStepperUI();
});
