/*
 * Copyright (c) 2011-2026 PrimeFaces Extensions
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package org.primefaces.extensions.component.monacoeditor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;

class MonacoEditorLocaleTest {

    private static final Set<String> TRANSLATIONS = Set.of("de", "fr", "pt_BR", "zh_CN", "zh_TW");

    private static String resolve(final String languageTag) {
        return MonacoEditorCommonRenderer.resolveEditorLocale(Locale.forLanguageTag(languageTag), TRANSLATIONS::contains);
    }

    @Test
    void prefersLanguageAndCountry() {
        assertEquals("pt_BR", resolve("pt-BR"));
        assertEquals("zh_TW", resolve("zh-Hant-TW"));
    }

    @Test
    void fallsBackToLanguage() {
        assertEquals("de", resolve("de-DE"));
        assertEquals("fr", resolve("fr"));
    }

    @Test
    void fallsBackToEnglish() {
        assertEquals("en", resolve("en-US"));
        assertEquals("en", resolve("pt-PT"));
        assertEquals("en", resolve("nl"));
        assertEquals("en", resolve(""));
    }
}
