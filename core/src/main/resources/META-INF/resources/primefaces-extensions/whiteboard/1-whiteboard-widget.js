PrimeFaces.component.ExtWhiteboard = class extends PrimeFaces.component.DeferredComponent {

    init(cfg) {
        super.init(cfg);
        this.input = $(this.jqId + '_input');
        this.container = $(this.jqId + '_canvas');
        this.excalidrawAPI = null;
        this.reactRoot = null;
        this._updateReactProps = null;
        this._changeTimer = null;
        this._themeObserver = null;
        this._initialized = false;
        this._lastSignature = null;
        this._suppressNextChange = false;

        this.disabled = cfg.disabled === true;
        this.readOnly = cfg.readOnly === true;
        this.zenMode = cfg.zenMode === true;
        this.gridMode = cfg.gridMode === true;
        this.themeMode = (cfg.theme || 'auto').toLowerCase();
        this.debounce = typeof cfg.debounce === 'number' ? cfg.debounce : 300;

        if (this.disabled) {
            this.input.attr('disabled', 'disabled');
            this.jq.addClass('p-state-disabled');
        }

        const extender = this.cfg.extender;
        if (extender) {
            if (typeof extender === 'function') {
                extender.call(this);
            } else {
                PrimeFaces.error('Extender value is not a javascript function!');
            }
        }

        this.renderDeferred();
    }

    _render() {
        const lib = window.PrimeFacesExcalidraw;
        if (!lib || !this.container.length) {
            PrimeFaces.error('Excalidraw library is not loaded.');
            return;
        }

        if (this.cfg.assetPath) {
            window.EXCALIDRAW_ASSET_PATH = this.cfg.assetPath;
        }

        const initialScene = this._parseScene(this.input.val());
        this._lastSignature = null;

        const baseProps = {
            initialData: initialScene,
            theme: this._resolveTheme(this.themeMode),
            langCode: this._resolveLangCode(this.cfg.locale),
            viewModeEnabled: this.readOnly || this.disabled,
            zenModeEnabled: this.zenMode,
            gridModeEnabled: this.gridMode,
            name: this.cfg.name || undefined,
            autoFocus: this.cfg.autoFocus === true,
            detectScroll: this.cfg.detectScroll !== false,
            handleKeyboardGlobally: this.cfg.handleKeyboardGlobally === true,
            UIOptions: this._buildUIOptions(),
            excalidrawAPI: (api) => this._onApiReady(api),
            onChange: (elements, appState, files) => this._onSceneChange(elements, appState, files),
            onPointerDown: () => this.callBehavior('pointerDown'),
            onPointerUp: () => this.callBehavior('pointerUp')
        };

        if (this.cfg.excalidrawProps && typeof this.cfg.excalidrawProps === 'object') {
            Object.assign(baseProps, this.cfg.excalidrawProps);
        }

        const React = lib.React;
        const Excalidraw = lib.Excalidraw;
        const widget = this;

        function WhiteboardHost() {
            const state = React.useState(baseProps);
            const props = state[0];
            const setProps = state[1];

            React.useEffect(() => {
                widget._updateReactProps = (patch) => {
                    setProps((prev) => Object.assign({}, prev, patch));
                };
                return () => {
                    widget._updateReactProps = null;
                };
            }, []);

            const children = [];
            if (widget.cfg.showMainMenu === false && lib.MainMenu) {
                children.push(React.createElement(lib.MainMenu, { key: 'empty-menu' }));
            }
            if (widget.cfg.showWelcomeScreen === true && lib.WelcomeScreen) {
                children.push(React.createElement(lib.WelcomeScreen, { key: 'welcome' }));
            }

            return React.createElement(Excalidraw, props, children.length > 0 ? children : null);
        }

        this.reactRoot = lib.createRoot(this.container[0]);
        this.reactRoot.render(React.createElement(WhiteboardHost));

        if (this.themeMode === 'auto') {
            this._observeColorScheme();
        }
    }

    _onApiReady(api) {
        this.excalidrawAPI = api;
        if (!this._initialized && api) {
            this._initialized = true;
            this.callBehavior('initialize');
        }
    }

    _onSceneChange(elements, appState, files) {
        if (!elements) {
            return;
        }
        const signature = this._computeSignature(elements, appState, files);
        if (this._lastSignature === null) {
            this._lastSignature = signature;
            return;
        }
        if (signature === this._lastSignature) {
            return;
        }
        this._lastSignature = signature;

        if (this._suppressNextChange) {
            this._suppressNextChange = false;
            return;
        }

        const lib = window.PrimeFacesExcalidraw;
        const serialized = lib.serializeAsJSON(elements, appState, files || {}, 'local');
        this.input.val(serialized);

        this._scheduleChangeBehavior();
    }

    _scheduleChangeBehavior() {
        if (!this.hasBehavior('change')) {
            return;
        }
        if (this._changeTimer) {
            clearTimeout(this._changeTimer);
            this._changeTimer = null;
        }
        if (this.debounce <= 0) {
            this.callBehavior('change');
            return;
        }
        this._changeTimer = setTimeout(() => {
            this._changeTimer = null;
            this.callBehavior('change');
        }, this.debounce);
    }

    _computeSignature(elements, appState, files) {
        let parts = [];
        let deletedCount = 0;
        if (Array.isArray(elements)) {
            for (let i = 0; i < elements.length; i++) {
                const el = elements[i];
                if (!el) {
                    continue;
                }
                if (el.isDeleted) {
                    deletedCount++;
                } else {
                    parts.push(el.id + ':' + (el.version || 0) + ':' + (el.versionNonce || 0));
                }
            }
        }
        const fileKeys = files ? Object.keys(files).sort().join(',') : '';
        const bg = appState && appState.viewBackgroundColor ? appState.viewBackgroundColor : '';
        return parts.join('|') + '#' + deletedCount + '#' + fileKeys + '#' + bg;
    }

    _parseScene(raw) {
        if (!raw || typeof raw !== 'string') {
            return null;
        }
        const trimmed = raw.trim();
        if (!trimmed) {
            return null;
        }
        try {
            const parsed = JSON.parse(trimmed);
            if (Array.isArray(parsed)) {
                return { elements: parsed };
            }
            if (parsed && typeof parsed === 'object') {
                return {
                    elements: Array.isArray(parsed.elements) ? parsed.elements : [],
                    appState: parsed.appState && typeof parsed.appState === 'object' ? parsed.appState : undefined,
                    files: parsed.files && typeof parsed.files === 'object' ? parsed.files : undefined
                };
            }
        } catch (err) {
            PrimeFaces.error('Whiteboard failed to parse initial scene JSON: ' + err.message);
        }
        return null;
    }

    _buildUIOptions() {
        const allowExport = this.cfg.allowExport !== false;
        const canvasActions = {
            export: allowExport ? { saveFileToDisk: true } : false,
            saveAsImage: allowExport,
            saveToActiveFile: false,
            loadScene: this.cfg.allowLoadScene !== false,
            clearCanvas: this.cfg.allowClearCanvas !== false,
            toggleTheme: this.cfg.allowToggleTheme !== false,
            changeViewBackgroundColor: this.cfg.allowChangeBackgroundColor !== false
        };
        if (this.cfg.uiOptions && typeof this.cfg.uiOptions === 'object') {
            return Object.assign({ canvasActions }, this.cfg.uiOptions);
        }
        return { canvasActions };
    }

    _resolveTheme(theme) {
        const mode = (theme || 'auto').toLowerCase();
        if (mode === 'dark') {
            return 'dark';
        }
        if (mode === 'light') {
            return 'light';
        }
        return this._isDarkTheme() ? 'dark' : 'light';
    }

    _isDarkTheme() {
        return PrimeFaces.env.getThemeContrast() === 'dark'
            || document.documentElement.getAttribute('data-dark') === 'true';
    }

    _observeColorScheme() {
        if (typeof MutationObserver === 'undefined') {
            return;
        }
        this._themeObserver = new MutationObserver(() => {
            if (this.themeMode === 'auto' && this._updateReactProps) {
                this._updateReactProps({ theme: this._resolveTheme('auto') });
            }
        });
        this._themeObserver.observe(document.documentElement, {
            attributes: true,
            attributeFilter: ['data-dark', 'class']
        });
    }

    _resolveLangCode(locale) {
        const raw = locale || PrimeFaces.settings.locale || 'en';
        const normalized = String(raw).replace('_', '-');
        const lower = normalized.toLowerCase();
        if (lower === 'en' || lower.startsWith('en-')) {
            return 'en';
        }
        const defaults = {
            ar: 'ar-SA',
            bg: 'bg-BG',
            ca: 'ca-ES',
            cs: 'cs-CZ',
            da: 'da-DK',
            de: 'de-DE',
            el: 'el-GR',
            es: 'es-ES',
            fa: 'fa-IR',
            fi: 'fi-FI',
            fr: 'fr-FR',
            he: 'he-IL',
            hi: 'hi-IN',
            hu: 'hu-HU',
            id: 'id-ID',
            it: 'it-IT',
            ja: 'ja-JP',
            ko: 'ko-KR',
            lt: 'lt-LT',
            lv: 'lv-LV',
            nb: 'nb-NO',
            nl: 'nl-NL',
            no: 'nb-NO',
            pl: 'pl-PL',
            pt: 'pt-BR',
            ro: 'ro-RO',
            ru: 'ru-RU',
            sk: 'sk-SK',
            sl: 'sl-SI',
            sv: 'sv-SE',
            th: 'th-TH',
            tr: 'tr-TR',
            uk: 'uk-UA',
            vi: 'vi-VN',
            zh: 'zh-CN'
        };
        if (defaults[lower]) {
            return defaults[lower];
        }
        const parts = normalized.split('-');
        if (parts.length >= 2) {
            return parts[0].toLowerCase() + '-' + parts[1].toUpperCase();
        }
        return 'en';
    }

    refresh(cfg) {
        this._remove();
        super.refresh(cfg);
    }

    destroy() {
        this._remove();
        super.destroy();
    }

    _remove() {
        if (this._changeTimer) {
            clearTimeout(this._changeTimer);
            this._changeTimer = null;
        }
        if (this._themeObserver) {
            this._themeObserver.disconnect();
            this._themeObserver = null;
        }
        if (this.reactRoot) {
            this.reactRoot.unmount();
            this.reactRoot = null;
        }
        this.excalidrawAPI = null;
        this._updateReactProps = null;
        this._initialized = false;
    }

    getAPI() {
        return this.excalidrawAPI;
    }

    isReady() {
        return this.excalidrawAPI !== null;
    }

    getElements() {
        return this.excalidrawAPI ? this.excalidrawAPI.getSceneElements() : [];
    }

    getSceneJSON() {
        if (!this.excalidrawAPI) {
            return this.input.val() || '';
        }
        const lib = window.PrimeFacesExcalidraw;
        return lib.serializeAsJSON(
            this.excalidrawAPI.getSceneElements(),
            this.excalidrawAPI.getAppState(),
            this.excalidrawAPI.getFiles() || {},
            'local'
        );
    }

    getValue() {
        return this.getSceneJSON();
    }

    setValue(scene) {
        return this.loadScene(scene);
    }

    loadScene(scene) {
        const parsed = typeof scene === 'string' ? this._parseScene(scene) : scene;
        if (!this.excalidrawAPI) {
            if (typeof scene === 'string') {
                this.input.val(scene);
            }
            return;
        }
        const lib = window.PrimeFacesExcalidraw;
        const elements = parsed && Array.isArray(parsed.elements) ? parsed.elements : [];
        const appState = parsed && parsed.appState ? parsed.appState : undefined;
        const files = parsed && parsed.files ? parsed.files : undefined;

        if (files && Object.keys(files).length > 0 && this.excalidrawAPI.addFiles) {
            this.excalidrawAPI.addFiles(Object.values(files));
        }
        const restored = lib.restore({ elements, appState, files }, null, null);
        this.excalidrawAPI.updateScene({
            elements: restored.elements,
            appState: parsed && parsed.appState ? restored.appState : undefined
        });

        const serialized = this.getSceneJSON();
        this.input.val(serialized);
        this._lastSignature = this._computeSignature(
            this.excalidrawAPI.getSceneElements(),
            this.excalidrawAPI.getAppState(),
            this.excalidrawAPI.getFiles()
        );
    }

    clear() {
        if (this.excalidrawAPI) {
            this.excalidrawAPI.resetScene();
            const serialized = this.getSceneJSON();
            this.input.val(serialized);
            this._lastSignature = this._computeSignature(
                this.excalidrawAPI.getSceneElements(),
                this.excalidrawAPI.getAppState(),
                this.excalidrawAPI.getFiles()
            );
            this._scheduleChangeBehavior();
        } else {
            this.input.val('');
        }
    }

    setTheme(theme) {
        this.themeMode = (theme || 'auto').toLowerCase();
        if (this._updateReactProps) {
            this._updateReactProps({ theme: this._resolveTheme(this.themeMode) });
        }
        if (this.themeMode === 'auto' && !this._themeObserver) {
            this._observeColorScheme();
        } else if (this.themeMode !== 'auto' && this._themeObserver) {
            this._themeObserver.disconnect();
            this._themeObserver = null;
        }
    }

    setReadOnly(readOnly) {
        this.readOnly = readOnly === true;
        if (this.readOnly) {
            this.input.attr('readonly', 'readonly');
        } else {
            this.input.removeAttr('readonly');
        }
        if (this._updateReactProps) {
            this._updateReactProps({ viewModeEnabled: this.readOnly || this.disabled });
        }
    }

    setZenMode(enabled) {
        this.zenMode = enabled === true;
        if (this._updateReactProps) {
            this._updateReactProps({ zenModeEnabled: this.zenMode });
        }
    }

    setGridMode(enabled) {
        this.gridMode = enabled === true;
        if (this._updateReactProps) {
            this._updateReactProps({ gridModeEnabled: this.gridMode });
        }
    }

    scrollToContent(opts) {
        if (this.excalidrawAPI) {
            this.excalidrawAPI.scrollToContent(undefined, opts);
        }
    }

    enable() {
        this.disabled = false;
        this.input.removeAttr('disabled');
        this.jq.removeClass('p-state-disabled');
        if (this._updateReactProps) {
            this._updateReactProps({ viewModeEnabled: this.readOnly });
        }
    }

    disable() {
        this.disabled = true;
        this.input.attr('disabled', 'disabled');
        this.jq.addClass('p-state-disabled');
        if (this._updateReactProps) {
            this._updateReactProps({ viewModeEnabled: true });
        }
    }

    async exportToSvg(options) {
        if (!this.excalidrawAPI) {
            return null;
        }
        const lib = window.PrimeFacesExcalidraw;
        const appState = this.excalidrawAPI.getAppState();
        return lib.exportToSvg(Object.assign({
            elements: this.excalidrawAPI.getSceneElements(),
            appState: {
                exportBackground: true,
                viewBackgroundColor: appState.viewBackgroundColor,
                exportWithDarkMode: appState.theme === 'dark'
            },
            files: this.excalidrawAPI.getFiles()
        }, options || {}));
    }

    async exportToBlob(options) {
        if (!this.excalidrawAPI) {
            return null;
        }
        const lib = window.PrimeFacesExcalidraw;
        const appState = this.excalidrawAPI.getAppState();
        return lib.exportToBlob(Object.assign({
            elements: this.excalidrawAPI.getSceneElements(),
            appState: {
                exportBackground: true,
                viewBackgroundColor: appState.viewBackgroundColor,
                exportWithDarkMode: appState.theme === 'dark'
            },
            files: this.excalidrawAPI.getFiles(),
            mimeType: 'image/png'
        }, options || {}));
    }

    async exportToDataUrl(mimeType, quality) {
        const blob = await this.exportToBlob({
            mimeType: mimeType || 'image/png',
            quality: quality
        });
        if (!blob) {
            return null;
        }
        return new Promise((resolve, reject) => {
            const reader = new FileReader();
            reader.onloadend = () => resolve(reader.result);
            reader.onerror = reject;
            reader.readAsDataURL(blob);
        });
    }

    async downloadImage(filename, mimeType) {
        const type = mimeType || 'image/png';
        const baseName = filename || this.cfg.name || 'whiteboard';
        let blob;
        let extension;
        if (type === 'image/svg+xml') {
            const svg = await this.exportToSvg();
            if (!svg) {
                return;
            }
            blob = new Blob([svg.outerHTML], { type: 'image/svg+xml;charset=utf-8' });
            extension = '.svg';
        } else {
            blob = await this.exportToBlob({ mimeType: type });
            if (!blob) {
                return;
            }
            extension = type === 'image/jpeg' ? '.jpg' : type === 'image/webp' ? '.webp' : '.png';
        }
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = baseName.endsWith(extension) ? baseName : baseName + extension;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);
    }
};
