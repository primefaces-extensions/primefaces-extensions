PrimeFaces.component.ExtFaceAuth = class extends PrimeFaces.component.BaseComponent {

    init(cfg) {
        super.init(cfg);
        this.cfg = cfg;
        this.mode = cfg.mode || 'verify';
        this.showGuide = cfg.showGuide !== false;
        this.allowUpload = cfg.allowUpload === true;
        this.countdownSeconds = typeof cfg.countdown === 'number' ? Math.max(0, cfg.countdown) : 0;
        this.disabled = cfg.disabled === true;
        this.customCaptureLabel = cfg.captureLabel || null;

        this._countdownTimer = null;
        this._lastCapture = null;
        this._state = 'idle';

        this.video = this.jq.find('.p-faceauth-video')[0] || null;
        this.preview = this.jq.find('.p-faceauth-preview');
        this.guide = this.jq.find('.p-faceauth-guide');
        this.placeholder = this.jq.find('.p-faceauth-placeholder');
        this.countdownEl = this.jq.find('.p-faceauth-countdown');
        this.statusEl = this.jq.find('.p-faceauth-status');
        this.fileInput = this.jq.find('.p-faceauth-file-input');

        this.btnStart = this.jq.find('.p-faceauth-btn-start');
        this.btnCapture = this.jq.find('.p-faceauth-btn-capture');
        this.btnRetake = this.jq.find('.p-faceauth-btn-retake');
        this.btnSwitch = this.jq.find('.p-faceauth-btn-switch');
        this.btnStop = this.jq.find('.p-faceauth-btn-stop');
        this.btnUpload = this.jq.find('.p-faceauth-btn-upload');

        this.camera = new PrimeFaces.extensions.VisionCamera(this.video, {
            captureWidth: cfg.captureWidth || 480,
            captureHeight: cfg.captureHeight || 360,
            imageMime: cfg.imageMime || 'image/jpeg',
            imageQuality: typeof cfg.imageQuality === 'number' ? cfg.imageQuality : 0.85,
            facingMode: cfg.facingMode || 'user',
            deviceId: cfg.deviceId || null
        });

        if (this.cfg.extender) {
            if (typeof this.cfg.extender === 'function') {
                this.cfg.extender.call(this);
            } else {
                PrimeFaces.error('Extender value is not a javascript function!');
            }
        }

        this._bindEvents();
        this._applyDisabledState();
        this._syncUi();

        if (cfg.autoStart && !this.disabled) {
            this.start();
        }
    }

    _bindEvents() {
        const ns = '.faceauth-' + this.id;
        this.btnStart.off(ns).on('click' + ns, () => this.start());
        this.btnCapture.off(ns).on('click' + ns, () => this.capture());
        this.btnRetake.off(ns).on('click' + ns, () => this.retake());
        this.btnSwitch.off(ns).on('click' + ns, () => this.switchCamera());
        this.btnStop.off(ns).on('click' + ns, () => this.stop());
        this.btnUpload.off(ns).on('click' + ns, () => this.triggerUpload());
        this.fileInput.off(ns).on('change' + ns, (e) => this._handleFileChange(e));
    }

    start() {
        if (this.disabled) {
            return Promise.resolve(false);
        }

        this._clearCountdown();
        this._hideStatus();
        this._state = 'starting';
        this._syncUi();

        return this.camera.start()
            .then(() => {
                if (this.disabled) {
                    this.camera.stop();
                    return false;
                }
                this._state = 'live';
                this._syncUi();

                if (this.cfg.onready) {
                    this.cfg.onready.call(this);
                }
                if (this.hasBehavior('ready')) {
                    this.callBehavior('ready');
                }
                return true;
            })
            .catch((err) => {
                if (err && err.cancelled) {
                    return false;
                }
                this._state = 'idle';
                this._syncUi();
                this._reportError(err.code || 'STREAM_ERROR', err.message || 'Unable to start camera.');
                return false;
            });
    }

    stop() {
        this._clearCountdown();
        this.camera.stop();
        this._state = 'idle';
        this._hideStatus();
        this._syncUi();
    }

    capture() {
        if (this.disabled || this._state !== 'live') {
            return null;
        }
        if (this.countdownSeconds > 0) {
            this._startCountdown(this.countdownSeconds);
            return null;
        }
        return this._captureVideoFrame();
    }

    retake() {
        if (this.disabled) {
            return;
        }
        const wasUpload = this._lastCapture && this._lastCapture.source === 'upload';
        this._lastCapture = null;
        this.preview.removeAttr('src');
        this._hideStatus();
        if (this.camera.isActive()) {
            this._state = 'live';
            this._syncUi();
        } else if (wasUpload) {
            this._state = 'idle';
            this._syncUi();
        } else {
            this.start();
        }
    }

    switchCamera() {
        if (this.disabled) {
            return Promise.resolve(false);
        }
        this._clearCountdown();
        this._hideStatus();
        return this.camera.switchCamera()
            .then(() => {
                this._state = 'live';
                this._syncUi();
                return true;
            })
            .catch((err) => {
                if (err && err.cancelled) {
                    return false;
                }
                this._state = 'idle';
                this._syncUi();
                this._reportError(err.code || 'STREAM_ERROR', err.message || 'Unable to switch camera.');
                return false;
            });
    }

    triggerUpload() {
        if (this.disabled || !this.allowUpload || !this.fileInput.length) {
            return;
        }
        this.fileInput.val('');
        this.fileInput[0].click();
    }

    captureFromDataUrl(dataUrl, source) {
        if (this.disabled) {
            return Promise.resolve(null);
        }
        return this.camera.captureDataUrl(dataUrl, source || 'upload')
            .then((frame) => this._commitCapture(frame))
            .catch((err) => {
                this._reportError(err.code || 'INVALID_IMAGE', err.message || 'Unable to decode selected image.');
                return null;
            });
    }

    setMode(mode) {
        if (mode === 'verify' || mode === 'enroll' || mode === 'capture') {
            this.mode = mode;
            if (!this.customCaptureLabel) {
                const label = mode === 'enroll' ? 'Enroll' : (mode === 'capture' ? 'Capture' : 'Verify');
                this.btnCapture.find('.p-faceauth-btn-label').text(label);
            }
        }
    }

    getLastCapture() {
        return this._lastCapture;
    }

    isActive() {
        return this.camera.isActive();
    }

    isDisabled() {
        return this.disabled;
    }

    disable() {
        this.disabled = true;
        this.stop();
        this._applyDisabledState();
    }

    enable() {
        this.disabled = false;
        this._applyDisabledState();
    }

    _startCountdown(seconds) {
        this._clearCountdown();
        this._state = 'countdown';
        this._syncUi();

        let remaining = seconds;
        this.countdownEl.text(String(remaining)).removeClass('p-faceauth-hidden');

        this._countdownTimer = window.setInterval(() => {
            remaining -= 1;
            if (remaining <= 0) {
                this._clearCountdown();
                this._captureVideoFrame();
            } else {
                this.countdownEl.text(String(remaining));
            }
        }, 1000);
    }

    _clearCountdown() {
        if (this._countdownTimer !== null) {
            window.clearInterval(this._countdownTimer);
            this._countdownTimer = null;
        }
        this.countdownEl.addClass('p-faceauth-hidden').text('');
    }

    _captureVideoFrame() {
        try {
            const frame = this.camera.captureVideoFrame();
            return this._commitCapture(frame);
        } catch (err) {
            this._reportError(err.code || 'CAPTURE_ERROR', err.message || 'Failed to capture video frame.');
            return null;
        }
    }

    _commitCapture(frame) {
        const capture = {
            dataUri: frame.dataUri,
            contentType: frame.contentType,
            width: frame.width,
            height: frame.height,
            mode: this.mode,
            source: frame.source
        };

        this._lastCapture = capture;
        this.preview.attr('src', capture.dataUri);
        this._state = 'captured';
        this._hideStatus();
        this._syncUi();

        if (this.cfg.oncapture) {
            this.cfg.oncapture.call(this, capture);
        }
        if (this.hasBehavior('capture')) {
            this.callBehavior('capture', {
                params: [
                    { name: this.id + '_image', value: capture.dataUri },
                    { name: this.id + '_width', value: String(capture.width) },
                    { name: this.id + '_height', value: String(capture.height) },
                    { name: this.id + '_mode', value: capture.mode },
                    { name: this.id + '_source', value: capture.source }
                ]
            });
        }
        return capture;
    }

    _handleFileChange(e) {
        const files = e.target && e.target.files;
        if (!files || !files.length) {
            return;
        }
        const file = files[0];
        if (!file.type || !/^image\/(jpeg|png|webp)$/i.test(file.type)) {
            this._reportError('INVALID_IMAGE', 'Please select a JPEG, PNG, or WebP image.');
            return;
        }
        const reader = new FileReader();
        reader.onload = () => this.captureFromDataUrl(reader.result, 'upload');
        reader.onerror = () => this._reportError('INVALID_IMAGE', 'Could not read selected file.');
        reader.readAsDataURL(file);
    }

    _syncUi() {
        const isLive = this._state === 'live';
        const isCountdown = this._state === 'countdown';
        const isCaptured = this._state === 'captured';
        const isIdle = this._state === 'idle' || this._state === 'starting';

        this.placeholder.toggleClass('p-faceauth-hidden', !isIdle);
        this.preview.toggleClass('p-faceauth-hidden', !isCaptured);
        if (this.video) {
            $(this.video).toggleClass('p-faceauth-hidden', !(isLive || isCountdown));
        }
        this.guide.toggleClass('p-faceauth-hidden', !(this.showGuide && (isLive || isCountdown)));

        this.btnStart.toggleClass('p-faceauth-hidden', !isIdle);
        this.btnCapture.toggleClass('p-faceauth-hidden', !isLive);
        this.btnRetake.toggleClass('p-faceauth-hidden', !isCaptured);
        this.btnStop.toggleClass('p-faceauth-hidden', !(isLive || isCountdown || (isCaptured && this.isActive())));
        this.btnSwitch.toggleClass('p-faceauth-hidden', !(isLive && this.camera.hasMultipleDevices()));
    }

    _applyDisabledState() {
        this.jq.toggleClass('p-state-disabled', this.disabled);
        this.jq.find('.p-faceauth-btn, .p-faceauth-file-input').prop('disabled', this.disabled);
    }

    _showStatus(message, isError) {
        this.statusEl
            .text(message)
            .toggleClass('p-faceauth-status-error', isError === true)
            .removeClass('p-faceauth-hidden');
    }

    _hideStatus() {
        this.statusEl.addClass('p-faceauth-hidden').removeClass('p-faceauth-status-error').text('');
    }

    _reportError(code, message) {
        this._showStatus(message, true);
        const detail = { code: code, message: message };
        if (this.cfg.onerror) {
            this.cfg.onerror.call(this, detail);
        }
        if (this.hasBehavior('error')) {
            this.callBehavior('error', {
                params: [
                    { name: this.id + '_errorCode', value: code },
                    { name: this.id + '_errorMessage', value: message }
                ]
            });
        }
    }

    refresh(cfg) {
        this._clearCountdown();
        this.camera.stop();
        super.refresh(cfg);
    }

    destroy() {
        const ns = '.faceauth-' + this.id;
        this.jq.find('.p-faceauth-btn, .p-faceauth-file-input').off(ns);
        this._clearCountdown();
        this.camera.stop();
        super.destroy();
    }
};
