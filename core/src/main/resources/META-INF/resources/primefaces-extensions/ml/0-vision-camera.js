PrimeFaces.extensions = PrimeFaces.extensions || {};

PrimeFaces.extensions.VisionCamera = class {

    constructor(videoEl, options) {
        const opts = options || {};
        this.video = videoEl || null;
        this.captureWidth = opts.captureWidth || 480;
        this.captureHeight = opts.captureHeight || 360;
        this.imageMime = opts.imageMime || 'image/jpeg';
        this.imageQuality = typeof opts.imageQuality === 'number' ? opts.imageQuality : 0.85;
        this.facingMode = opts.facingMode || 'user';
        this.deviceId = opts.deviceId || null;
        this.stream = null;
        this.devices = [];
        this.deviceIndex = 0;
        this._startToken = 0;
    }

    isActive() {
        return !!(this.stream && this.stream.active);
    }

    hasMultipleDevices() {
        return this.devices.length > 1;
    }

    start() {
        if (!navigator.mediaDevices || typeof navigator.mediaDevices.getUserMedia !== 'function') {
            return Promise.reject({
                code: 'UNSUPPORTED',
                message: 'Camera access requires HTTPS (or localhost) and MediaDevices support.'
            });
        }

        this.stop();
        const token = ++this._startToken;

        const videoConstraints = {
            width: { ideal: this.captureWidth },
            height: { ideal: this.captureHeight }
        };
        if (this.deviceId) {
            videoConstraints.deviceId = { exact: this.deviceId };
        } else {
            videoConstraints.facingMode = { ideal: this.facingMode };
        }

        return navigator.mediaDevices.getUserMedia({ video: videoConstraints, audio: false })
            .then((stream) => {
                if (token !== this._startToken) {
                    this._stopStream(stream);
                    return Promise.reject({ code: 'CANCELLED', cancelled: true, message: 'Camera start was cancelled.' });
                }
                this.stream = stream;
                if (this.video) {
                    this.video.srcObject = stream;
                    const playPromise = this.video.play();
                    if (playPromise && typeof playPromise.catch === 'function') {
                        playPromise.catch(() => {});
                    }
                }
                return this.enumerateVideoDevices().then(() => {
                    if (token !== this._startToken) {
                        this._stopStream(stream);
                        if (this.stream === stream) {
                            this.stream = null;
                            if (this.video && this.video.srcObject === stream) {
                                this.video.srcObject = null;
                            }
                        }
                        return Promise.reject({ code: 'CANCELLED', cancelled: true, message: 'Camera start was cancelled.' });
                    }
                    return stream;
                });
            })
            .catch((err) => {
                if (err && err.cancelled) {
                    return Promise.reject(err);
                }
                if (token !== this._startToken) {
                    return Promise.reject({ code: 'CANCELLED', cancelled: true, message: 'Camera start was cancelled.' });
                }
                return Promise.reject(PrimeFaces.extensions.VisionCamera.mapMediaError(err));
            });
    }

    stop() {
        this._startToken += 1;
        if (this.stream) {
            this._stopStream(this.stream);
            this.stream = null;
        }
        if (this.video) {
            this.video.srcObject = null;
        }
    }

    _stopStream(stream) {
        if (stream && typeof stream.getTracks === 'function') {
            stream.getTracks().forEach((track) => track.stop());
        }
    }

    switchCamera() {
        if (this.devices.length > 1) {
            this.deviceIndex = (this.deviceIndex + 1) % this.devices.length;
            this.deviceId = this.devices[this.deviceIndex].deviceId;
        } else {
            this.deviceId = null;
            this.facingMode = this.facingMode === 'user' ? 'environment' : 'user';
        }
        return this.start();
    }

    enumerateVideoDevices() {
        if (!navigator.mediaDevices || typeof navigator.mediaDevices.enumerateDevices !== 'function') {
            return Promise.resolve([]);
        }
        return navigator.mediaDevices.enumerateDevices()
            .then((list) => {
                this.devices = list.filter((d) => d.kind === 'videoinput');
                return this.devices;
            })
            .catch(() => []);
    }

    captureVideoFrame() {
        if (!this.video || this.video.videoWidth === 0 || this.video.videoHeight === 0) {
            throw { code: 'CAPTURE_ERROR', message: 'Video stream is not ready for capture.' };
        }
        return this.encodeElement(this.video, this.video.videoWidth, this.video.videoHeight, 'camera');
    }

    captureDataUrl(dataUrl, source) {
        if (!dataUrl || typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/')) {
            return Promise.reject({ code: 'INVALID_IMAGE', message: 'Provided input is not a valid image data URI.' });
        }
        return new Promise((resolve, reject) => {
            const img = new Image();
            img.onload = () => {
                try {
                    resolve(this.encodeElement(img, img.naturalWidth, img.naturalHeight, source || 'upload'));
                } catch (err) {
                    reject({ code: 'CAPTURE_ERROR', message: err && err.message ? err.message : 'Failed to encode image.' });
                }
            };
            img.onerror = () => reject({ code: 'INVALID_IMAGE', message: 'Unable to decode selected image.' });
            img.src = dataUrl;
        });
    }

    encodeElement(sourceEl, srcWidth, srcHeight, sourceType) {
        const targetW = this.captureWidth;
        const targetH = this.captureHeight;
        const canvas = document.createElement('canvas');
        canvas.width = targetW;
        canvas.height = targetH;

        const ctx = canvas.getContext('2d');
        const srcRatio = srcWidth / srcHeight;
        const targetRatio = targetW / targetH;
        let sx = 0;
        let sy = 0;
        let sw = srcWidth;
        let sh = srcHeight;

        if (srcRatio > targetRatio) {
            sw = srcHeight * targetRatio;
            sx = (srcWidth - sw) / 2;
        } else if (srcRatio < targetRatio) {
            sh = srcWidth / targetRatio;
            sy = (srcHeight - sh) / 2;
        }

        ctx.drawImage(sourceEl, sx, sy, sw, sh, 0, 0, targetW, targetH);

        const dataUri = this.imageMime === 'image/png'
            ? canvas.toDataURL('image/png')
            : canvas.toDataURL(this.imageMime, this.imageQuality);

        const mimeMatch = /^data:([^;]+);base64,/.exec(dataUri);
        return {
            dataUri: dataUri,
            contentType: mimeMatch ? mimeMatch[1] : this.imageMime,
            width: targetW,
            height: targetH,
            source: sourceType
        };
    }

    static mapMediaError(err) {
        if (err && err.code && err.message) {
            return err;
        }
        const name = err && err.name ? err.name : '';
        if (name === 'NotAllowedError' || name === 'PermissionDeniedError') {
            return { code: 'PERMISSION_DENIED', message: 'Camera permission was denied.' };
        }
        if (name === 'NotFoundError' || name === 'DevicesNotFoundError') {
            return { code: 'NO_CAMERA', message: 'No camera device was found.' };
        }
        if (name === 'NotReadableError' || name === 'TrackStartError') {
            return { code: 'CAMERA_BUSY', message: 'Camera is already in use by another application.' };
        }
        return { code: 'STREAM_ERROR', message: err && err.message ? err.message : 'Unable to start camera.' };
    }
};
