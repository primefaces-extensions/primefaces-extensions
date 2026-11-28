/**
 * PrimeFaces Extensions CreditCard Widget.
 *
 * @author Melloware mellowaredev@gmail.com
 * @since 8.0.1
 */
PrimeFaces.component.ExtCreditCard = class extends PrimeFaces.component.BaseComponent {

    /**
     * @override
     * @inheritdoc
     * @param {PrimeFaces.component.PartialComponentCfg<PrimeFaces.component.BaseComponentCfg>} cfg
     */
    init(cfg) {
        super.init(cfg);
        this.cfg.container = this.jqId;
        this.form = this.jq.closest('form');
        this.cfg.form = PrimeFaces.escapeClientId(this.form.attr('id'));

        // Card.js looks fields up by name ('input[name="number"]' etc.) unless a selector
        // override is given. JSF prefixes names with the form id, so resolve the
        // for* client ids (e.g. of p:inputText) to id selectors instead.
        this.selectors = {
            numberInput: this.toSelector(this.cfg.forNumber, 'number'),
            nameInput: this.toSelector(this.cfg.forName, 'name'),
            expiryInput: this.toSelector(this.cfg.forExpiry, 'expiry'),
            cvcInput: this.toSelector(this.cfg.forCvc, 'cvc')
        };
        Object.assign(this.cfg, this.selectors);

        this.card = new Card(this.cfg);

        this.bindListeners();
    }

    /**
     * Builds the CSS selector of one card field.
     *
     * @param {string} [clientId] the resolved client id of the input, if any
     * @param {string} name the default HTML name Card.js looks for
     * @returns {string} the selector
     */
    toSelector(clientId, name) {
        return clientId ? PrimeFaces.escapeClientId(clientId) : 'input[name="' + name + '"]';
    }

    /**
     * Finds the input of one card field in the form.
     *
     * @param {string} field one of numberInput, nameInput, expiryInput, cvcInput
     * @returns {JQuery} the input
     */
    findInput(field) {
        return this.form.find(this.selectors[field]);
    }

    /**
     * GitHub #791: If any input box values have changed dynamically then
     * trigger blur/change for Card.js to pick up the changes. Especially
     * after AJAX postback.
     */
    bindListeners() {
        var $this = this;
        this.addRefreshListener(function () {
            $(document).ready(function () {
                for (var field in $this.selectors) {
                    $this.findInput(field).each(function () {
                        if (this.value) {
                            this.dispatchEvent(new Event('blur'));
                            this.dispatchEvent(new Event('change'));
                        }
                    });
                }
            });
        });
    }

    /**
     * Flips the card to the back of the card.
     */
    flipToBack() {
        this.findInput('nameInput').each(function () {
            this.dispatchEvent(new Event('blur'));
        });
        this.findInput('cvcInput').each(function () {
            this.dispatchEvent(new Event('focus'));
        });
    }

    /**
     * Flips the card to the front of the card.
     */
    flipToFront() {
        this.findInput('cvcInput').each(function () {
            this.dispatchEvent(new Event('blur'));
        });
        this.findInput('nameInput').each(function () {
            this.dispatchEvent(new Event('focus'));
        });
    }
};
