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

import java.util.Locale;

import jakarta.faces.application.Resource;
import jakarta.faces.application.ResourceHandler;
import jakarta.faces.application.ResourceHandlerWrapper;
import jakarta.faces.application.ResourceWrapper;

import org.primefaces.util.Constants;

/**
 * Appends a version that changes on every start ({@code v=}) to the URLs of all other resources (showcase, theming, webjars, ...), so browsers don't keep
 * serving an old layout.css from their cache after a redeploy. The primefaces* libraries (including primefaces-extensions) already get the build/startup
 * version of PrimeFaces Extensions ({@code e=}). The version of PrimeFaces itself can't be used: it stays the same across deploys of the showcase.
 */
public class ShowcaseResourceHandler extends ResourceHandlerWrapper {

    /** Startup time, so every deploy gets new resource URLs. */
    private static final String VERSION = Long.toString(System.currentTimeMillis(), Character.MAX_RADIX);

    public ShowcaseResourceHandler(final ResourceHandler wrapped) {
        super(wrapped);
    }

    @Override
    public Resource createResource(final String resourceName) {
        return wrapResource(super.createResource(resourceName), null);
    }

    @Override
    public Resource createResource(final String resourceName, final String libraryName) {
        return wrapResource(super.createResource(resourceName, libraryName), libraryName);
    }

    @Override
    public Resource createResource(final String resourceName, final String libraryName, final String contentType) {
        return wrapResource(super.createResource(resourceName, libraryName, contentType), libraryName);
    }

    private static Resource wrapResource(final Resource resource, final String libraryName) {
        if (resource == null || (libraryName != null && libraryName.toLowerCase(Locale.ROOT).startsWith(Constants.LIBRARY))) {
            return resource;
        }
        return new VersionedResource(resource);
    }

    /**
     * Appends {@link #VERSION} to the request path.
     */
    private static final class VersionedResource extends ResourceWrapper {

        VersionedResource(final Resource resource) {
            super(resource);
        }

        @Override
        public String getRequestPath() {
            final String path = super.getRequestPath();
            return path + (path.contains("?") ? "&" : "?") + "v=" + VERSION;
        }

        @Override
        public String toString() {
            return getWrapped().toString();
        }
    }
}
