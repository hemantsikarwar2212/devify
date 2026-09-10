document.addEventListener('DOMContentLoaded', () => {
  let currentStep = 1;
  const totalSteps = 6;
  const STORAGE_KEY = 'devify_config_v2';

  const checkmarkSvg = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>`;

  // Central Form State
  const defaultState = {
    appName: 'Devify',
    serverPort: '8080',
    appUrl: 'http://localhost:8080',
    frontendUrl: 'http://localhost:3000',
    dbPreset: 'postgres',
    dbUrl: 'jdbc:postgresql://localhost:5432/devify',
    dbUsername: 'postgres',
    dbPassword: '',
    jwtSecret: 'devifyDefaultJwtSecretKeyMustBe32CharsOrLonger!',
    jwtAccess: '15m',
    jwtRefresh: '7d',
    oauthEnabled: true,
    googleEnabled: false,
    googleClientId: '',
    googleClientSecret: '',
    githubEnabled: false,
    githubClientId: '',
    githubClientSecret: '',
    mailPreset: 'mailpit',
    mailHost: 'localhost',
    mailPort: '1025',
    mailUsername: '',
    mailPassword: '',
    mailFrom: 'no-reply@devify.local',
    mailAuth: false,
    mailTls: false,
    otpLength: '6',
    otpExpiration: '5m',
    logProvider: 'stdout',
    logUrl: 'http://localhost:3100',
    otelEndpoint: 'http://localhost:4317',
    logToken: ''
  };

  let state = { ...defaultState };

  // Load Persisted Config
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved) {
      state = { ...defaultState, ...JSON.parse(saved) };
    }
  } catch (e) {
    console.warn('Could not read saved config', e);
  }

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (e) {
      console.warn('Could not save config', e);
    }
  }

  // Populate DOM from State
  function populateDomFromState() {
    const setVal = (id, val) => {
      const el = document.getElementById(id);
      if (el) el.value = val !== undefined ? val : '';
    };
    const setChk = (id, val) => {
      const el = document.getElementById(id);
      if (el) el.checked = Boolean(val);
    };

    setVal('appName', state.appName);
    setVal('serverPort', state.serverPort);
    setVal('appUrl', state.appUrl);
    setVal('frontendUrl', state.frontendUrl);

    setVal('dbPreset', state.dbPreset);
    setVal('dbUrl', state.dbUrl);
    setVal('dbUsername', state.dbUsername);
    setVal('dbPassword', state.dbPassword);

    setVal('jwtSecret', state.jwtSecret);
    setVal('jwtAccess', state.jwtAccess);
    setVal('jwtRefresh', state.jwtRefresh);

    setChk('oauthEnabled', state.oauthEnabled);
    setChk('googleEnabled', state.googleEnabled);
    setVal('googleClientId', state.googleClientId);
    setVal('googleClientSecret', state.googleClientSecret);

    setChk('githubEnabled', state.githubEnabled);
    setVal('githubClientId', state.githubClientId);
    setVal('githubClientSecret', state.githubClientSecret);

    setVal('mailPreset', state.mailPreset);
    setVal('mailHost', state.mailHost);
    setVal('mailPort', state.mailPort);
    setVal('mailUsername', state.mailUsername);
    setVal('mailPassword', state.mailPassword);
    setVal('mailFrom', state.mailFrom);
    setChk('mailAuth', state.mailAuth);
    setChk('mailTls', state.mailTls);
    setVal('otpExpiration', state.otpExpiration);

    setVal('logProvider', state.logProvider);
    setVal('logUrl', state.logUrl);
    setVal('otelEndpoint', state.otelEndpoint);

    updateOAuthVisibility();
    updateObservabilityVisibility();
    updateSecretStrength(state.jwtSecret);
    updateEnvPreview();
  }

  // Pull State from DOM
  function pullStateFromDom() {
    const getVal = (id) => document.getElementById(id)?.value ?? '';
    const getChk = (id) => Boolean(document.getElementById(id)?.checked);

    state.appName = getVal('appName');
    state.serverPort = getVal('serverPort');
    state.appUrl = getVal('appUrl');
    state.frontendUrl = getVal('frontendUrl');

    state.dbPreset = getVal('dbPreset');
    state.dbUrl = getVal('dbUrl');
    state.dbUsername = getVal('dbUsername');
    state.dbPassword = getVal('dbPassword');

    state.jwtSecret = getVal('jwtSecret');
    state.jwtAccess = getVal('jwtAccess');
    state.jwtRefresh = getVal('jwtRefresh');

    state.oauthEnabled = getChk('oauthEnabled');
    state.googleEnabled = getChk('googleEnabled');
    state.googleClientId = getVal('googleClientId');
    state.googleClientSecret = getVal('googleClientSecret');

    state.githubEnabled = getChk('githubEnabled');
    state.githubClientId = getVal('githubClientId');
    state.githubClientSecret = getVal('githubClientSecret');

    state.mailPreset = getVal('mailPreset');
    state.mailHost = getVal('mailHost');
    state.mailPort = getVal('mailPort');
    state.mailUsername = getVal('mailUsername');
    state.mailPassword = getVal('mailPassword');
    state.mailFrom = getVal('mailFrom');
    state.mailAuth = getChk('mailAuth');
    state.mailTls = getChk('mailTls');
    state.otpExpiration = getVal('otpExpiration');

    state.logProvider = getVal('logProvider');
    state.logUrl = getVal('logUrl');
    state.otelEndpoint = getVal('otelEndpoint');

    saveState();
    updateEnvPreview();
  }

  // ==========================================
  // Validation Logic per Step
  // ==========================================
  function validateStep(stepNumber, markErrors = true) {
    pullStateFromDom();
    let isValid = true;

    const setError = (fieldId, hasErr) => {
      const field = document.getElementById(fieldId);
      if (field) {
        if (hasErr && markErrors) {
          field.classList.add('has-error');
        } else {
          field.classList.remove('has-error');
        }
      }
      if (hasErr) isValid = false;
    };

    if (stepNumber === 1) {
      setError('field-appName', !state.appName.trim());
      const port = parseInt(state.serverPort, 10);
      setError('field-serverPort', isNaN(port) || port < 1 || port > 65535);
      setError('field-appUrl', !state.appUrl.startsWith('http://') && !state.appUrl.startsWith('https://'));
      setError('field-frontendUrl', !state.frontendUrl.startsWith('http://') && !state.frontendUrl.startsWith('https://'));
    } else if (stepNumber === 2) {
      setError('field-dbUrl', !state.dbUrl.trim());
      setError('field-dbUsername', !state.dbUsername.trim());
    } else if (stepNumber === 3) {
      setError('field-jwtSecret', !state.jwtSecret || state.jwtSecret.length < 32);
    } else if (stepNumber === 4) {
      if (state.oauthEnabled) {
        if (state.googleEnabled) {
          setError('field-googleClientId', !state.googleClientId.trim());
          setError('field-googleClientSecret', !state.googleClientSecret.trim());
        } else {
          setError('field-googleClientId', false);
          setError('field-googleClientSecret', false);
        }
        if (state.githubEnabled) {
          setError('field-githubClientId', !state.githubClientId.trim());
          setError('field-githubClientSecret', !state.githubClientSecret.trim());
        } else {
          setError('field-githubClientId', false);
          setError('field-githubClientSecret', false);
        }
      } else {
        setError('field-googleClientId', false);
        setError('field-googleClientSecret', false);
        setError('field-githubClientId', false);
        setError('field-githubClientSecret', false);
      }
    } else if (stepNumber === 5) {
      setError('field-mailHost', !state.mailHost.trim());
      const port = parseInt(state.mailPort, 10);
      setError('field-mailPort', isNaN(port) || port < 1);
      setError('field-mailFrom', !state.mailFrom.includes('@'));
    }

    return isValid;
  }

  function validateAllSteps(markErrors = true) {
    let allValid = true;
    for (let s = 1; s <= 5; s++) {
      if (!validateStep(s, markErrors)) {
        allValid = false;
      }
    }
    return allValid;
  }

  function updateValidationSummary() {
    for (let s = 1; s <= 5; s++) {
      const chip = document.getElementById(`chip-step-${s}`);
      const valid = validateStep(s, false);
      if (chip) {
        if (valid) {
          chip.className = 'validation-chip valid';
          chip.textContent = chip.textContent.replace('⚠', '✓').replace(/^[^✓]*/, '✓ ');
        } else {
          chip.className = 'validation-chip invalid';
          chip.textContent = chip.textContent.replace('✓', '⚠').replace(/^[^⚠]*/, '⚠ ');
        }
      }
    }
    const chipObs = document.getElementById('chip-step-6');
    if (chipObs) {
      chipObs.className = 'validation-chip valid';
    }
  }

  // Stepper Transition
  function goToStep(step) {
    if (step < 1) step = 1;
    if (step > totalSteps) step = totalSteps;

    // Validate current step before advancing forward
    if (step > currentStep) {
      const valid = validateStep(currentStep, true);
      if (!valid) {
        showToast('Please correct marked fields before proceeding.');
        return;
      }
    }

    currentStep = step;

    // Update Sidebar Navigation
    document.querySelectorAll('.step-item').forEach((item, idx) => {
      const stepIdx = idx + 1;
      const badge = document.getElementById(`badge-${stepIdx}`);
      
      item.classList.remove('active', 'completed');
      if (badge) badge.className = 'step-badge';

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

    // Toggle Panels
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
      updateValidationSummary();
      updateEnvPreview();
    } else {
      if (btnNext) btnNext.style.display = 'inline-flex';
      if (exportGroup) exportGroup.style.display = 'none';
    }

    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // Sidebar item navigation (allow jumping to previously completed or adjacent steps)
  document.querySelectorAll('.step-item').forEach(item => {
    item.addEventListener('click', () => {
      const targetStep = parseInt(item.getAttribute('data-step'), 10);
      if (targetStep) {
        if (targetStep <= currentStep || validateStep(currentStep, true)) {
          goToStep(targetStep);
        }
      }
    });
  });

  // Validation Chip Jumps
  document.querySelectorAll('.validation-chip[data-jump]').forEach(chip => {
    chip.addEventListener('click', () => {
      const target = parseInt(chip.getAttribute('data-jump'), 10);
      if (target) goToStep(target);
    });
  });

  // Next / Previous Buttons
  const btnNext = document.getElementById('btnNextStep');
  if (btnNext) {
    btnNext.addEventListener('click', () => {
      if (validateStep(currentStep, true)) {
        goToStep(currentStep + 1);
      }
    });
  }

  const btnPrev = document.getElementById('btnPrevStep');
  if (btnPrev) {
    btnPrev.addEventListener('click', () => {
      goToStep(currentStep - 1);
    });
  }

  // Password Visibility Toggle Button
  document.querySelectorAll('.password-toggle-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const targetId = btn.getAttribute('data-target');
      const input = document.getElementById(targetId);
      if (input) {
        if (input.type === 'password') {
          input.type = 'text';
          btn.textContent = '🔒';
        } else {
          input.type = 'password';
          btn.textContent = '👁️';
        }
      }
    });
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
      pullStateFromDom();
    });
  }

  // Test DB Connection Button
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
          dbStatus.className = 'status-card success';
          dbStatus.textContent = '✓ Database connection successful: ' + data.message;
        } else {
          dbStatus.className = 'status-card error';
          dbStatus.textContent = '✕ Unable to connect to database: ' + (data.error || 'Check host, port and credentials.');
        }
      } catch (err) {
        dbStatus.style.display = 'flex';
        dbStatus.className = 'status-card error';
        dbStatus.textContent = '✕ Unable to connect to database: ' + err.message;
      } finally {
        btnTestDb.disabled = false;
        btnTestDb.innerHTML = originalText;
      }
    });
  }

  // JWT Secret Generator & Strength Indicator
  function updateSecretStrength(secret) {
    const bar = document.getElementById('secretStrengthBar');
    const text = document.getElementById('secretStrengthText');
    if (!bar || !text) return;

    if (!secret || secret.length < 16) {
      bar.className = 'strength-bar weak';
      text.textContent = 'Weak (Needs at least 32 characters for 256 bits)';
    } else if (secret.length < 32) {
      bar.className = 'strength-bar medium';
      text.textContent = `Moderate (${secret.length} characters — 256 bits requires 32)`;
    } else {
      bar.className = 'strength-bar strong';
      text.textContent = `256-bit Cryptographic Grade (${secret.length} characters)`;
    }
  }

  const jwtSecretInput = document.getElementById('jwtSecret');
  if (jwtSecretInput) {
    jwtSecretInput.addEventListener('input', (e) => {
      updateSecretStrength(e.target.value);
    });
  }

  const btnGenKey = document.getElementById('btnGenKey');
  if (btnGenKey) {
    btnGenKey.addEventListener('click', async () => {
      btnGenKey.disabled = true;
      try {
        const res = await fetch('/devify/api/generate-key', { method: 'POST' });
        const data = await res.json();
        if (data.key) {
          document.getElementById('jwtSecret').value = data.key;
          updateSecretStrength(data.key);
          showToast('256-bit cryptographic secret generated');
          pullStateFromDom();
        }
      } catch {
        const arr = new Uint8Array(32);
        window.crypto.getRandomValues(arr);
        const secret = btoa(String.fromCharCode.apply(null, arr)).replace(/=/g, '');
        document.getElementById('jwtSecret').value = secret;
        updateSecretStrength(secret);
        showToast('256-bit cryptographic secret generated');
        pullStateFromDom();
      } finally {
        btnGenKey.disabled = false;
      }
    });
  }

  // OAuth2 Toggle Logic
  function updateOAuthVisibility() {
    const isEnabled = document.getElementById('oauthEnabled')?.checked;
    const wrapper = document.getElementById('oauthProvidersWrapper');
    const notice = document.getElementById('oauthDisabledNotice');
    if (wrapper) wrapper.style.display = isEnabled ? 'block' : 'none';
    if (notice) notice.style.display = isEnabled ? 'none' : 'block';
  }

  document.getElementById('oauthEnabled')?.addEventListener('change', updateOAuthVisibility);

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
      pullStateFromDom();
    });
  }

  // Test Mail Sending
  const btnTestMail = document.getElementById('btnTestMail');
  const mailStatus = document.getElementById('mailStatus');
  if (btnTestMail) {
    btnTestMail.addEventListener('click', async () => {
      const to = document.getElementById('testMailTo').value;
      if (!to || !to.includes('@')) {
        showToast('Please specify a valid recipient email');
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
          mailStatus.textContent = '✓ Verification test email dispatched: ' + data.message;
        } else {
          mailStatus.className = 'status-card error';
          mailStatus.textContent = '✕ Test dispatch failed: ' + (data.error || 'Verify SMTP credentials.');
        }
      } catch (err) {
        mailStatus.style.display = 'flex';
        mailStatus.className = 'status-card error';
        mailStatus.textContent = '✕ Dispatch error: ' + err.message;
      } finally {
        btnTestMail.disabled = false;
        btnTestMail.innerHTML = originalText;
      }
    });
  }

  // Observability Visibility Toggle
  function updateObservabilityVisibility() {
    const provider = document.getElementById('logProvider')?.value;
    const wrapLoki = document.getElementById('wrapLogUrl');
    const wrapOtel = document.getElementById('wrapOtelEndpoint');
    if (wrapLoki) wrapLoki.style.display = provider === 'loki' ? 'block' : 'none';
    if (wrapOtel) wrapOtel.style.display = provider === 'otlp' ? 'block' : 'none';
  }

  document.getElementById('logProvider')?.addEventListener('change', () => {
    updateObservabilityVisibility();
    pullStateFromDom();
  });

  // Real-Time .env Specification Generator
  function generateEnvContent(showSecrets = false) {
    const mask = (val) => {
      if (!val) return '';
      return showSecrets ? val : '********';
    };

    const s = state;
    const dbDialect = s.dbPreset === 'mysql' ? 'mysql' : s.dbPreset === 'h2' ? 'h2' : 'postgresql';

    let content = `# ==============================================================================
# DEVIFY ENVIRONMENT SPECIFICATION (.env)
# Generated via Devify Environment Setup Console
# ==============================================================================

# Application
APP_NAME=${s.appName || 'Devify'}
SERVER_PORT=${s.serverPort || '8080'}
BACKEND_URL=${s.appUrl || 'http://localhost:8080'}
CLIENT_URL=${s.frontendUrl || 'http://localhost:3000'}

# Database
DB_DIALECT=${dbDialect}
DB_URL=${s.dbUrl || 'jdbc:postgresql://localhost:5432/devify'}
DB_USERNAME=${s.dbUsername || 'postgres'}
DB_PASSWORD=${mask(s.dbPassword)}

# JWT
JWT_SECRET=${mask(s.jwtSecret)}
JWT_ACCESS_EXPIRATION=${s.jwtAccess || '15m'}
JWT_REFRESH_EXPIRATION=${s.jwtRefresh || '7d'}

# OAuth2
OAUTH2_ENABLED=${Boolean(s.oauthEnabled)}
GOOGLE_CLIENT_ID=${s.oauthEnabled && s.googleEnabled ? s.googleClientId : ''}
GOOGLE_CLIENT_SECRET=${s.oauthEnabled && s.googleEnabled ? mask(s.googleClientSecret) : ''}
GITHUB_CLIENT_ID=${s.oauthEnabled && s.githubEnabled ? s.githubClientId : ''}
GITHUB_CLIENT_SECRET=${s.oauthEnabled && s.githubEnabled ? mask(s.githubClientSecret) : ''}

# Mail
MAIL_HOST=${s.mailHost || 'localhost'}
MAIL_PORT=${s.mailPort || '1025'}
MAIL_USERNAME=${s.mailUsername || ''}
MAIL_PASSWORD=${mask(s.mailPassword)}
MAIL_FROM=${s.mailFrom || 'no-reply@devify.local'}
MAIL_SMTP_AUTH=${Boolean(s.mailAuth)}
MAIL_STARTTLS=${Boolean(s.mailTls)}

# OTP
OTP_LENGTH=6
OTP_EXPIRATION=${s.otpExpiration || '5m'}

# Observability
OBSERVABILITY_PROVIDER=${s.logProvider || 'stdout'}\n`;

    if (s.logProvider === 'loki') {
      content += `LOG_REMOTE_URL=${s.logUrl || 'http://localhost:3100'}\n`;
    } else if (s.logProvider === 'otlp') {
      content += `OTEL_EXPORTER_OTLP_ENDPOINT=${s.otelEndpoint || 'http://localhost:4317'}\n`;
    }

    return content;
  }

  function updateEnvPreview() {
    const showSecrets = document.getElementById('chkShowSecrets')?.checked ?? false;
    const content = generateEnvContent(showSecrets);
    const envEl = document.getElementById('envCode');
    if (envEl) {
      envEl.textContent = content;
      const count = content.trim().split('\n').length;
      const countEl = document.getElementById('envLineCount');
      if (countEl) countEl.textContent = `${count} lines`;
    }

    // Modal sync
    const modalShowSecrets = document.getElementById('chkModalShowSecrets')?.checked ?? false;
    const modalEl = document.getElementById('modalEnvCode');
    if (modalEl) {
      modalEl.textContent = generateEnvContent(modalShowSecrets);
    }
  }

  document.getElementById('chkShowSecrets')?.addEventListener('change', updateEnvPreview);
  document.getElementById('chkModalShowSecrets')?.addEventListener('change', updateEnvPreview);
  document.getElementById('btnRegenerate')?.addEventListener('click', () => {
    pullStateFromDom();
    showToast('Preview refreshed');
  });

  // Attach Live Change Listeners to all inputs
  document.querySelectorAll('input, select').forEach(el => {
    el.addEventListener('input', () => {
      pullStateFromDom();
    });
    el.addEventListener('change', () => {
      pullStateFromDom();
    });
  });

  // Download Utility
  function triggerDownload(content) {
    const blob = new Blob([content], { type: 'text/plain' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = '.env';
    a.click();
    showToast('Downloaded .env specification');
  }

  // Copy .env
  document.getElementById('btnCopyEnv')?.addEventListener('click', () => {
    const content = generateEnvContent(true);
    navigator.clipboard.writeText(content).then(() => {
      showToast('Environment specification copied to clipboard');
    });
  });

  document.getElementById('btnDownloadEnv')?.addEventListener('click', () => {
    triggerDownload(generateEnvContent(true));
  });

  // Final Action: Generate .env Button
  document.getElementById('btnGenerateEnv')?.addEventListener('click', async () => {
    const allValid = validateAllSteps(true);
    if (!allValid) {
      showToast('Configuration contains invalid fields. Please review.');
      updateValidationSummary();
      return;
    }

    const content = generateEnvContent(true);
    triggerDownload(content);

    // Persist to backend
    try {
      const res = await fetch('/devify/api/save-env', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ content: content })
      });
      const data = await res.json();
      if (data.success) {
        const banner = document.getElementById('generateSuccessBanner');
        if (banner) banner.classList.add('show');
        showToast('✓ Environment configuration generated & saved to project root');
      }
    } catch (e) {
      const banner = document.getElementById('generateSuccessBanner');
      if (banner) banner.classList.add('show');
      showToast('Downloaded .env specification');
    }
  });

  // Reset Wizard Confirmation
  document.getElementById('btnResetWizard')?.addEventListener('click', () => {
    if (confirm('Are you sure you want to reset all wizard settings to default?')) {
      localStorage.removeItem(STORAGE_KEY);
      state = { ...defaultState };
      populateDomFromState();
      goToStep(1);
      showToast('Configuration reset to default');
    }
  });

  // Theme Toggle
  const themeToggleBtn = document.getElementById('themeToggleBtn');
  const themeToggleIcon = document.getElementById('themeToggleIcon');
  const themeToggleLabel = document.getElementById('themeToggleLabel');

  function applyTheme(theme) {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('devify_theme_v2', theme);
    localStorage.setItem('devify_theme', theme);
    if (theme === 'dark') {
      if (themeToggleIcon) themeToggleIcon.textContent = '☀️';
      if (themeToggleLabel) themeToggleLabel.textContent = 'Light';
    } else {
      if (themeToggleIcon) themeToggleIcon.textContent = '🌙';
      if (themeToggleLabel) themeToggleLabel.textContent = 'Dark';
    }
  }

  const savedTheme = localStorage.getItem('devify_theme_v2') || 'light';
  applyTheme(savedTheme);

  themeToggleBtn?.addEventListener('click', () => {
    const current = document.documentElement.getAttribute('data-theme') || 'light';
    applyTheme(current === 'light' ? 'dark' : 'light');
  });

  // Modal Live Preview Drawer
  const modalOverlay = document.getElementById('previewModalOverlay');
  document.getElementById('btnOpenModalPreview')?.addEventListener('click', () => {
    updateEnvPreview();
    modalOverlay?.classList.add('open');
  });
  document.getElementById('btnCloseModalPreview')?.addEventListener('click', () => {
    modalOverlay?.classList.remove('open');
  });
  modalOverlay?.addEventListener('click', (e) => {
    if (e.target === modalOverlay) modalOverlay.classList.remove('open');
  });

  document.getElementById('btnModalCopyEnv')?.addEventListener('click', () => {
    const showSecrets = document.getElementById('chkModalShowSecrets')?.checked ?? false;
    navigator.clipboard.writeText(generateEnvContent(showSecrets)).then(() => {
      showToast('Copied to clipboard');
    });
  });

  document.getElementById('btnModalDownloadEnv')?.addEventListener('click', () => {
    const showSecrets = document.getElementById('chkModalShowSecrets')?.checked ?? false;
    triggerDownload(generateEnvContent(showSecrets));
  });

  // Quick Copy Helper
  window.copyToClipboard = function(text) {
    navigator.clipboard.writeText(text).then(() => {
      showToast('Callback URL copied');
    });
  };

  function showToast(msg) {
    const toast = document.getElementById('toast');
    if (toast) {
      toast.textContent = msg;
      toast.style.display = 'block';
      setTimeout(() => { toast.style.display = 'none'; }, 3200);
    }
  }

  // Load Status from Starter API if available
  fetch('/devify/api/status')
    .then(res => res.json())
    .then(data => {
      if (data.database?.url) state.dbUrl = data.database.url;
      if (data.mail?.host) state.mailHost = data.mail.host;
      if (data.mail?.port) state.mailPort = data.mail.port;
      if (data.mail?.from) state.mailFrom = data.mail.from;
      if (data.appName) state.appName = data.appName;
      populateDomFromState();
    })
    .catch(() => {
      populateDomFromState();
    });

  // Init Step 1
  goToStep(1);
});
