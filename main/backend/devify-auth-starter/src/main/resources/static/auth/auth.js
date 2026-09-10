// Theme Synchronization
(function initTheme() {
  const saved = localStorage.getItem('devify_theme_v2') || localStorage.getItem('devify_theme');
  if (saved === 'dark') {
    document.documentElement.setAttribute('data-theme', 'dark');
  } else {
    document.documentElement.removeAttribute('data-theme');
  }
})();

function toggleAuthTheme() {
  const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
  const newTheme = isDark ? 'light' : 'dark';
  if (newTheme === 'dark') {
    document.documentElement.setAttribute('data-theme', 'dark');
  } else {
    document.documentElement.removeAttribute('data-theme');
  }
  localStorage.setItem('devify_theme_v2', newTheme);
  localStorage.setItem('devify_theme', newTheme);
}

// Helper: Alert Display
function showAlert(elId, msg, isSuccess = false) {
  const el = document.getElementById(elId);
  if (!el) return;
  el.className = 'auth-alert ' + (isSuccess ? 'success' : 'error');
  el.textContent = msg;
  el.style.display = 'block';
}

function hideAlert(elId) {
  const el = document.getElementById(elId);
  if (el) el.style.display = 'none';
}

// 6-Digit OTP Box Interactivity
function initOtpInputs(containerId, onComplete) {
  const container = document.getElementById(containerId);
  if (!container) return;

  const boxes = container.querySelectorAll('.otp-box');

  boxes.forEach((box, index) => {
    box.addEventListener('input', (e) => {
      const val = e.target.value;
      if (val.length > 1) {
        e.target.value = val.slice(-1);
      }
      if (val && index < boxes.length - 1) {
        boxes[index + 1].focus();
      }
      checkComplete();
    });

    box.addEventListener('keydown', (e) => {
      if (e.key === 'Backspace' && !box.value && index > 0) {
        boxes[index - 1].focus();
      }
    });

    box.addEventListener('paste', (e) => {
      e.preventDefault();
      const pasteData = (e.clipboardData || window.clipboardData).getData('text').trim();
      if (/^\d+$/.test(pasteData)) {
        const digits = pasteData.slice(0, boxes.length).split('');
        digits.forEach((digit, i) => {
          if (boxes[i]) boxes[i].value = digit;
        });
        if (digits.length < boxes.length) {
          boxes[digits.length].focus();
        } else {
          boxes[boxes.length - 1].focus();
        }
        checkComplete();
      }
    });
  });

  function getOtpValue() {
    let code = '';
    boxes.forEach(b => code += b.value);
    return code;
  }

  function checkComplete() {
    const code = getOtpValue();
    if (code.length === boxes.length && onComplete) {
      onComplete(code);
    }
  }

  return {
    getOtpValue: getOtpValue,
    clear: () => {
      boxes.forEach(b => b.value = '');
      boxes[0].focus();
    }
  };
}
