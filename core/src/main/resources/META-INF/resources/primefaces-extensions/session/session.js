/**
 * PrimeFaces Extensions Session Widget.
 *
 * @author Frank Cornelis
 * @since 12.0.4
 */
PrimeFaces.component.Session = class extends PrimeFaces.component.BaseComponent {

    init(cfg) {
        super.init(cfg);
        this.expiring = !!this.expiring;
        this.destroyed = false;
        this.registerMultipleWindowSupport();
        this.configureTimer();
        this.registerAjaxCallbacks();
    }

    /**
     * @override
     * @inheritdoc
     * @param {PrimeFaces.component.PartialComponentCfg<TCfg>} cfg
     */
    refresh(cfg) {
        this.cleanup();
        super.refresh(cfg);
    }

    /**
     * @override
     * @inheritdoc
     */
    destroy() {
        super.destroy();
        this.cleanup();
    }

    cleanup() {
        this.destroyed = true;
        this.cancelTimers();
        if (this.storageListener) {
            window.removeEventListener('storage', this.storageListener);
            this.storageListener = null;
        }
        $(document).off('pfAjaxComplete' + this.getAjaxNamespace());
    }

    /**
     * @private
     * @return {string} The jQuery event namespace of this widget.
     */
    getAjaxNamespace() {
        return '.session_' + this.id.replace(/:/g, '_');
    }

    /**
     * If multiple window support is true activity for this app in any browser tab resets the timer.
     */
    registerMultipleWindowSupport() {
        if (!this.cfg.multiWindowSupport) {
            return;
        }

        this.cfg.storageKey = PrimeFaces.createStorageKey("PrimeFaces", 'Session_lastActive', true);
        this.notifyOtherWindows();

        this.storageListener = (event) => {
            if (event.key === this.cfg.storageKey) {
                this.reset(false);
            }
        };
        window.addEventListener('storage', this.storageListener);
    }

    registerAjaxCallbacks() {
        const facesAjax = (window.faces && faces.ajax) || (window.jsf && jsf.ajax);
        if (facesAjax && !this.facesAjaxRegistered) {
            this.facesAjaxRegistered = true;
            facesAjax.addOnEvent((data) => {
                if (!this.destroyed && (!data || data.status === 'complete')) {
                    this.reset(true);
                }
            });
        }

        const namespace = this.getAjaxNamespace();
        $(document).off('pfAjaxComplete' + namespace).on('pfAjaxComplete' + namespace, (e, xhr) => {
            if (!xhr || xhr.status !== 0) {
                this.reset(true);
            }
        });
    }

    configureTimer() {
        let $this = this;
        let maxInactiveInterval = this.cfg.max_inactive_interval;
        let reactionPeriod = this.cfg.reactionPeriod;

        this.cancelTimers();

        if (maxInactiveInterval !== undefined) {
            let timeout = (Number(maxInactiveInterval) - reactionPeriod) * 1000;

            if (timeout > 0) {
                this.timer = PrimeFaces.queueTask(() => {
                    $this.timeoutCallback();
                }, timeout);
            }
        }
    }

    /**
     * Resets the session timers, invokes onreactivate if currently expiring, and optionally notifies other windows.
     * @param {boolean} [notify=true] Whether to notify other windows when multiWindowSupport is enabled.
     */
    reset(notify = true) {
        let wasExpiring = this.expiring;
        this.expiring = false;
        this.configureTimer();
        if (wasExpiring && this.cfg.onreactivate) {
            this.cfg.onreactivate.call(this);
        }
        if (notify) {
            this.notifyOtherWindows();
        }
    }

    /**
     * Set the local storage value to notify other windows.
     */
    notifyOtherWindows() {
        if (!this.cfg.multiWindowSupport) {
            return;
        }
        let key = this.cfg.storageKey;
        try {
            let prev = parseInt(localStorage.getItem(key), 10) || 0;
            localStorage.setItem(key, String(Math.max(Date.now(), prev + 1)));
        }
        catch (e) {
            PrimeFaces.warn('Session: localStorage unavailable, multiWindowSupport disabled. ' + e);
        }
    }

    timeoutCallback() {
        this.deleteExpireTimeout();
        this.expiring = true;
        if (this.cfg.onexpire) {
            this.cfg.onexpire.call(this);
        }
        let $this = this;
        this.expiredTimer = PrimeFaces.queueTask(() => {
            $this.expiredTimeoutCallback();
        }, this.cfg.reactionPeriod * 1000);
    }

    expiredTimeoutCallback() {
        this.deleteReactionTimeout();
        this.expiring = false;
        if (this.cfg.onexpired) {
            this.cfg.onexpired.call(this);
        }
    }

    /**
     * Cancels all current timers.
     */
    cancelTimers() {
        this.deleteExpireTimeout();
        this.deleteReactionTimeout();
    }

    /**
     * Callback when any JSF AJAX event completes resetting the timers.
     * @private
     */
    jsfAjaxEventCallback() {
        this.reset(false);
    }

    /**
     * Clears timer checking for expiration.
     * @private
     */
    deleteExpireTimeout() {
        window.clearTimeout(this.timer);
        this.timer = null;
    }

    /**
     * Clears the timer that fires after expiration + reaction period.
     * @private
     */
    deleteReactionTimeout() {
        window.clearTimeout(this.expiredTimer);
        this.expiredTimer = null;
    }

};
