/**
 * __PrimeFaces EChart Widget__
 *
 * Apache ECharts based components are a modern replacement for the older `<p:chart>` component. Each chart component has its
 * own model api that defines the data and the options to customize the graph.
 *
 * You can also define an extender function. The extender function allows access to the underlying
 * [echarts.js](https://echarts.apache.org/) API using the `setExtender` method of the model. You need to define
 * a global function and set it on the model, see the user guide for more details. The required typing of that function
 * is given by `PrimeFaces.component.ExtEChart.ChartExtender`.
 */
PrimeFaces.component.ExtEChart = class extends PrimeFaces.component.DeferredComponent {

    /**
     * @override
     * @inheritdoc
     * @param {PrimeFaces.component.PartialComponentCfg<TCfg>} cfg
     */
    init(cfg) {
        super.init(cfg);

        // user extension to configure chart
        let extender = this.cfg.extender;
        if (extender) {
            if (typeof extender === "function") {
                extender.call(this);
            } else {
                PrimeFaces.error("Extender value is not a javascript function!");
            }
        }

        this.renderDeferred();
    }

    /**
     * @override
     * @inheritdoc
     * @param {PrimeFaces.component.PartialComponentCfg<TCfg>} cfg
     */
    refresh(cfg) {
        this._remove();
        super.refresh(cfg);
    }

    /**
     * @override
     * @inheritdoc
     */
    destroy() {
        super.destroy();
        this._remove();
    }

    /**
     * Clean up this widget and remove elements from DOM.
     * @private
     */
    _remove() {
        if (this.chart) {
            this.unbindWindowResizeListener();
            this.chart.dispose();
        }
    }

    /**
     * @include
     * @override
     * @protected
     * @inheritdoc
     */
    _render() {
        // configure theme
        let theme = this.cfg.theme || PrimeFaces.env.getThemeContrast();

        // configure options
        let options = this.cfg.config;
        options.aria = {show: true};

        // initialize the chart
        this.chart = echarts.init(document.getElementById(this.id), theme);
        this.chart.setOption(options);

        this.bindWindowResizeListener();
        this.bindItemSelect();
    }

    /**
     * Sets up the window resize listener to make the chart responsive.
     * @private
     */
    bindWindowResizeListener() {
        let $this = this;
        $(window).on('resize.' + this.id, function() {
            $this.chart.resize();
        });
    }

    /**
     * Tears down the window resize listener.
     * @private
     */
    unbindWindowResizeListener() {
        $(window).off('resize.' + this.id);
    }

    /**
     * Setups the event listeners required by this widget when an item (data point) in the chart is selected.
     * @private
     */
    bindItemSelect() {
        if (!this.hasBehavior('itemSelect')) {
            return;
        }

        let $this = this;
        this.chart.on("click", function (event) {
            let params = [];
            for (const key in event) {
                if (Object.hasOwnProperty.call(event, key)) {
                    const value = event[key];
                    if (typeof value !== 'object' && typeof value !== 'function') {
                        params.push({
                            name: key,
                            value: value
                        });
                    }
                }
            }
            $this.callBehavior("itemSelect", {params});
        });
    }

    /**
     * Renders the chart as image. The dark theme is transparent, its light texts need a dark background in the image.
     * @private
     * @return {string} The data URL of the image.
     */
    _getImageURL() {
        let background = this.chart.getOption().backgroundColor;
        let transparent = !background || background === 'transparent';
        return this.chart.getDataURL(transparent && this.chart.getZr().isDarkMode() ? {backgroundColor: '#18181b'} : {});
    }

    /**
     * Return this chart as an image with a data source URL (`<img src="data:url" />`)
     * @return {HTMLImageElement} The content of this chart as an HTML IMAGE.
     */
    exportAsImage() {
        let img = new Image();
        img.src = this._getImageURL();
        return img;
    }

    /**
     * Send this chart to the printer.
     */
    print() {
        // Create a new image element
        let img = `<html><head><script>function s1(){setTimeout('s2()',10);}function s2(){window.print();window.close()}</script></head><body onload='s1()'><img src='${this._getImageURL()}'/></body></html>`;
        let pwa = window.open("about:blank", "_new");
        pwa.document.open();
        pwa.document.write(img);
        pwa.document.close();
    }
};