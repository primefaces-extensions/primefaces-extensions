/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

(function(root, factory) {
    if (typeof define === 'function' && define.amd) {
        // AMD. Register as an anonymous module.
        define(['exports', 'echarts'], factory);
    } else if (
        typeof exports === 'object' &&
        typeof exports.nodeName !== 'string'
    ) {
        // CommonJS
        factory(exports, require('echarts/lib/echarts'));
    } else {
        // Browser globals
        factory({}, root.echarts);
    }
})(this, function(exports, echarts) {
    var log = function(msg) {
        if (typeof console !== 'undefined') {
            console && console.error && console.error(msg);
        }
    };
    if (!echarts) {
        log('ECharts is not Loaded');
        return;
    }
    // PrimeFaces Extensions: neutral greys and softer series colors than the stock theme, on a transparent background,
    // so that the chart blends into the card, panel or dialog around it.
    var surface = '#18181b';
    var raised = '#27272a';
    var border = '#3f3f46';
    var gridLine = 'rgba(255,255,255,0.09)';
    var axisLine = '#52525b';
    var muted = '#71717a';
    var textPrimary = '#f4f4f5';
    var textSecondary = '#d4d4d8';
    var textMuted = '#a1a1aa';
    var accent = '#338ced';

    // the order keeps neighbours apart for color blind users, validate it again on changes
    var colorPalette = [
        '#338ced',
        '#e76624',
        '#00a888',
        '#d28e05',
        '#e24d8b',
        '#0aac23',
        '#9887ef',
        '#eb6263'
    ];

    var axisCommon = function () {
        return {
            axisLine: {
                lineStyle: {
                    color: axisLine
                }
            },
            axisTick: {
                lineStyle: {
                    color: axisLine
                }
            },
            axisLabel: {
                color: textMuted
            },
            nameTextStyle: {
                color: textMuted
            },
            splitLine: {
                lineStyle: {
                    color: gridLine
                }
            },
            splitArea: {
                areaStyle: {
                    color: ['rgba(255,255,255,0.02)', 'rgba(255,255,255,0.05)']
                }
            },
            minorSplitLine: {
                lineStyle: {
                    color: 'rgba(255,255,255,0.04)'
                }
            }
        };
    };

    var matrixAxis = function () {
        return {
            label: {
                color: textSecondary
            },
            itemStyle: {
                borderColor: border
            },
            dividerLineStyle: {
                color: axisLine
            }
        };
    };

    var radar = axisCommon();
    delete radar.nameTextStyle;
    radar.axisName = {
        color: textMuted
    };

    var theme = {
        darkMode: true,

        color: colorPalette,
        backgroundColor: 'transparent',
        textStyle: {
            color: textSecondary
        },
        title: {
            textStyle: {
                color: textPrimary
            },
            subtextStyle: {
                color: textMuted
            }
        },
        legend: {
            textStyle: {
                color: textSecondary
            },
            inactiveColor: axisLine,
            pageIconColor: textMuted,
            pageIconInactiveColor: axisLine,
            pageTextStyle: {
                color: textMuted
            }
        },
        tooltip: {
            backgroundColor: raised,
            defaultBorderColor: border,
            textStyle: {
                color: textPrimary
            }
        },
        axisPointer: {
            lineStyle: {
                color: muted
            },
            crossStyle: {
                color: muted
            },
            shadowStyle: {
                color: 'rgba(255,255,255,0.06)'
            },
            label: {
                color: textPrimary,
                backgroundColor: border
            }
        },
        toolbox: {
            iconStyle: {
                borderColor: textMuted
            },
            emphasis: {
                iconStyle: {
                    borderColor: accent
                }
            },
            feature: {
                dataView: {
                    backgroundColor: surface,
                    textColor: textPrimary,
                    textareaColor: raised,
                    textareaBorderColor: border,
                    buttonColor: accent,
                    buttonTextColor: surface
                }
            }
        },
        dataZoom: {
            borderColor: border,
            textStyle: {
                color: textMuted
            },
            brushStyle: {
                color: 'rgba(51,140,237,0.25)'
            },
            handleStyle: {
                color: raised,
                borderColor: textMuted
            },
            moveHandleStyle: {
                color: muted,
                opacity: 0.4
            },
            fillerColor: 'rgba(51,140,237,0.15)',
            emphasis: {
                handleStyle: {
                    color: border,
                    borderColor: accent
                },
                moveHandleStyle: {
                    color: textMuted,
                    opacity: 0.7
                }
            },
            dataBackground: {
                lineStyle: {
                    color: axisLine,
                    width: 1
                },
                areaStyle: {
                    color: axisLine
                }
            },
            selectedDataBackground: {
                lineStyle: {
                    color: accent
                },
                areaStyle: {
                    color: accent
                }
            }
        },
        visualMap: {
            textStyle: {
                color: textSecondary
            },
            handleStyle: {
                borderColor: muted
            }
        },
        timeline: {
            lineStyle: {
                color: axisLine
            },
            label: {
                color: textMuted
            },
            controlStyle: {
                color: textMuted,
                borderColor: textMuted
            }
        },
        calendar: {
            itemStyle: {
                color: 'transparent',
                borderColor: border
            },
            splitLine: {
                lineStyle: {
                    color: muted
                }
            },
            dayLabel: {
                color: textMuted
            },
            monthLabel: {
                color: textSecondary
            },
            yearLabel: {
                color: textSecondary
            }
        },
        matrix: {
            x: matrixAxis(),
            y: matrixAxis(),
            backgroundStyle: {
                borderColor: axisLine
            },
            body: {
                itemStyle: {
                    borderColor: border
                }
            }
        },
        timeAxis: axisCommon(),
        logAxis: axisCommon(),
        valueAxis: axisCommon(),
        categoryAxis: axisCommon(),
        radar: radar,

        line: {
            symbol: 'circle'
        },
        graph: {
            color: colorPalette
        },
        gauge: {
            title: {
                color: textSecondary
            },
            axisLine: {
                lineStyle: {
                    color: [[1, border]]
                }
            },
            axisLabel: {
                color: textMuted
            },
            detail: {
                color: textPrimary
            }
        },
        candlestick: {
            itemStyle: {
                color: '#eb6263',
                color0: '#00a888',
                borderColor: '#eb6263',
                borderColor0: '#00a888'
            }
        },
        funnel: {
            itemStyle: {
                borderColor: surface
            }
        },
        sunburst: {
            itemStyle: {
                borderColor: surface
            }
        },
        treemap: {
            breadcrumb: {
                itemStyle: {
                    color: border,
                    textStyle: {
                        color: textSecondary
                    }
                },
                emphasis: {
                    itemStyle: {
                        color: axisLine
                    }
                }
            }
        },
        map: {
            itemStyle: {
                borderColor: axisLine,
                areaColor: raised
            },
            label: {
                color: textMuted
            },
            emphasis: {
                label: {
                    color: textPrimary
                },
                itemStyle: {
                    areaColor: border
                }
            },
            select: {
                label: {
                    color: textPrimary
                },
                itemStyle: {
                    areaColor: axisLine
                }
            }
        },
        geo: {
            itemStyle: {
                borderColor: axisLine,
                areaColor: raised
            },
            label: {
                color: textMuted
            },
            emphasis: {
                label: {
                    color: textPrimary
                },
                itemStyle: {
                    areaColor: border
                }
            }
        }
    };

    theme.categoryAxis.splitLine.show = false;
    echarts.registerTheme('dark', theme);
});
