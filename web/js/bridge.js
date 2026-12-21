(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillBridge = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
  function n() {
    return typeof window !== 'undefined' && window.KBillNative ? window.KBillNative : null;
  }

  // Pending async callbacks invoked by Android WebView evaluateJavascript
  const pending = {};
  if (typeof window !== 'undefined') {
    window.__kbillCallback = function (id, payload) {
      const cb = pending[id];
      if (cb) {
        delete pending[id];
        cb(payload);
      }
    };
  }

  function registerCallback(fn) {
    const id = 'cb_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7);
    pending[id] = fn;
    return id;
  }

  return {
    isNative() {
      return Boolean(n());
    },

    // 1. Bluetooth ESC/POS Thermal Printer
    listPairedPrinters() {
      const nat = n();
      if (nat && typeof nat.listBluetoothPrinters === 'function') {
        try { return JSON.parse(nat.listBluetoothPrinters() || '[]'); } catch (_e) { return []; }
      }
      return [{ name: 'Browser Print Preview', address: 'PREVIEW' }];
    },

    printThermalReceipt(macAddress, receiptText) {
      const nat = n();
      if (nat && typeof nat.printEscPos === 'function') {
        return JSON.parse(nat.printEscPos(macAddress || '', receiptText));
      }
      if (typeof window !== 'undefined' && typeof window.print === 'function') {
        window.print();
        return { ok: true, mode: 'browser_print' };
      }
      return { ok: false, error: 'Printer unavailable' };
    },

    // 2. WhatsApp & PDF Receipt Sharing
    shareWhatsApp(phone, message) {
      const nat = n();
      if (nat && typeof nat.shareWhatsApp === 'function') {
        nat.shareWhatsApp(phone || '', message);
        return true;
      }
      const cleanPhone = String(phone || '').replace(/[^\d]/g, '');
      const url = `https://wa.me/${cleanPhone}?text=${encodeURIComponent(message)}`;
      if (typeof window !== 'undefined') window.open(url, '_blank');
      return true;
    },

    sharePdfReceipt(title, lines) {
      const nat = n();
      if (nat && typeof nat.sharePdfReceipt === 'function') {
        nat.sharePdfReceipt(title, JSON.stringify(lines));
        return true;
      }
      if (typeof window !== 'undefined' && typeof window.print === 'function') {
        window.print();
        return true;
      }
      return false;
    },

    // 3. Contacts Import
    pickContact() {
      return new Promise((resolve) => {
        const nat = n();
        if (nat && typeof nat.pickContact === 'function') {
          const cbId = registerCallback(res => resolve(res || null));
          nat.pickContact(cbId);
        } else {
          resolve(null);
        }
      });
    },

    // 4. Biometric / PIN App Lock
    authenticateBiometric() {
      return new Promise((resolve) => {
        const nat = n();
        if (nat && typeof nat.authenticateBiometric === 'function') {
          const cbId = registerCallback(res => resolve(Boolean(res && res.ok)));
          nat.authenticateBiometric(cbId);
        } else {
          resolve(false);
        }
      });
    },

    // 5. QR Scanner
    scanQrCode() {
      return new Promise((resolve) => {
        const nat = n();
        if (nat && typeof nat.scanQrCode === 'function') {
          const cbId = registerCallback(res => resolve(res && res.text ? res.text : null));
          nat.scanQrCode(cbId);
        } else {
          resolve(null);
        }
      });
    },

    // 6. Customer GPS Location Tagging
    getCurrentLocation() {
      return new Promise((resolve) => {
        const nat = n();
        if (nat && typeof nat.getCurrentLocation === 'function') {
          const cbId = registerCallback(res => resolve(res || null));
          nat.getCurrentLocation(cbId);
        } else if (typeof navigator !== 'undefined' && navigator.geolocation) {
          navigator.geolocation.getCurrentPosition(
            pos => resolve({ latitude: pos.coords.latitude, longitude: pos.coords.longitude }),
            () => resolve(null),
            { timeout: 8000 }
          );
        } else {
          resolve(null);
        }
      });
    }
  };
}));
