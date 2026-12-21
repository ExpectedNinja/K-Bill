(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillI18n = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
  const LANGUAGES = [
    { code: 'en', name: 'English' },
    { code: 'hi', name: 'हिन्दी (Hindi)' },
    { code: 'bn', name: 'বাংলা (Bengali)' },
    { code: 'gu', name: 'ગુજરાતી (Gujarati)' },
    { code: 'kn', name: 'ಕನ್ನಡ (Kannada)' },
    { code: 'ml', name: 'മലയാളം (Malayalam)' },
    { code: 'mr', name: 'मराठी (Marathi)' },
    { code: 'ta', name: 'தமிழ் (Tamil)' },
    { code: 'te', name: 'తెలుగు (Telugu)' }
  ];

  class I18nEngine {
    constructor() {
      this.lang = 'en';
      this.dict = {};
      this.fallback = {};
    }

    async load(langCode = 'en', loader = null) {
      this.lang = LANGUAGES.some(l => l.code === langCode) ? langCode : 'en';
      if (loader) {
        this.fallback = await loader('en');
        this.dict = this.lang === 'en' ? this.fallback : await loader(this.lang);
        return this.dict;
      }
      if (typeof fetch === 'function') {
        try {
          const enRes = await fetch('i18n/en.json');
          if (enRes.ok) this.fallback = await enRes.json();
          if (this.lang !== 'en') {
            const res = await fetch(`i18n/${this.lang}.json`);
            this.dict = res.ok ? await res.json() : this.fallback;
          } else {
            this.dict = this.fallback;
          }
        } catch (_e) {
          this.dict = this.fallback;
        }
      }
      return this.dict;
    }

    t(key, defaultText = '') {
      return this.dict[key] || this.fallback[key] || defaultText || key;
    }
  }

  return { LANGUAGES, I18nEngine };
}));
