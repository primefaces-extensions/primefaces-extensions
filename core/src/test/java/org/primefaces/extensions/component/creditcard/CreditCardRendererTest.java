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
package org.primefaces.extensions.component.creditcard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class CreditCardRendererTest {

    @Test
    void plainTextIsUnchanged() {
        // the JS encoder writes spaces as \x20, which the browser decodes back to a space
        assertEquals("Optimus\\x20Prime", CreditCardRenderer.toJsString("Optimus Prime"));
    }

    @Test
    void nullIsEmpty() {
        assertEquals("", CreditCardRenderer.toJsString(null));
    }

    @Test
    void literalBackslashNIsLineBreak() {
        assertEquals("valid\\nthru", CreditCardRenderer.toJsString("valid\\nthru"));
        assertEquals("valid\\nthru", CreditCardRenderer.toJsString("valid\nthru"));
    }

    @Test
    void quoteCannotEndJsString() {
        final String escaped = CreditCardRenderer.toJsString("O'Brien");
        assertFalse(escaped.contains("'"), escaped);
    }

    @Test
    void markupIsNotInsertedAsHtml() {
        final String escaped = CreditCardRenderer.toJsString("<img src=x onerror=alert(1)>");
        assertFalse(escaped.contains("<"), escaped);
        assertFalse(escaped.contains("\\x3c"), escaped);
        assertFalse(escaped.contains("\\u003c"), escaped);
    }
}
