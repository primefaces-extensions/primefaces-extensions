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
package org.primefaces.extensions.showcase.util;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/**
 * Scrapers never send the session cookie back, so each of their requests allocates a session which then idles until it times out. A new session therefore only
 * gets a short timeout, and the configured one once the client proves it keeps cookies by sending the session id back - which a real browser does with its very
 * next request.
 * <p>
 * Registered in web.xml both as listener (shortens new sessions) and as filter (restores the configured timeout).
 */
public class SessionTimeoutFilter implements Filter, HttpSessionListener {

    /**
     * Timeout of a session whose cookie never came back yet, in seconds. Long enough that a visitor who reads a demo before the first click does not run into a
     * ViewExpiredException.
     */
    private static final int UNCONFIRMED_TIMEOUT = 5 * 60;

    private int confirmedTimeout;

    @Override
    public void init(final FilterConfig filterConfig) {
        confirmedTimeout = filterConfig.getServletContext().getSessionTimeout() * 60;
    }

    @Override
    public void sessionCreated(final HttpSessionEvent se) {
        final HttpSession session = se.getSession();
        if (session.getMaxInactiveInterval() > UNCONFIRMED_TIMEOUT) {
            session.setMaxInactiveInterval(UNCONFIRMED_TIMEOUT);
        }
    }

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain) throws IOException, ServletException {
        if (request instanceof HttpServletRequest) {
            final HttpServletRequest httpRequest = (HttpServletRequest) request;
            if (confirmedTimeout > UNCONFIRMED_TIMEOUT && httpRequest.isRequestedSessionIdValid()) {
                final HttpSession session = httpRequest.getSession(false);
                if (session != null && session.getMaxInactiveInterval() < confirmedTimeout) {
                    session.setMaxInactiveInterval(confirmedTimeout);
                }
            }
        }

        chain.doFilter(request, response);
    }
}
