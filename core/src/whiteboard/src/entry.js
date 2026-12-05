import React from 'react';
import { createRoot } from 'react-dom/client';
import {
    CaptureUpdateAction,
    Excalidraw,
    Footer,
    MIME_TYPES,
    MainMenu,
    THEME,
    WelcomeScreen,
    convertToExcalidrawElements,
    exportToBlob,
    exportToCanvas,
    exportToSvg,
    restore,
    serializeAsJSON
} from '@excalidraw/excalidraw';
import '@excalidraw/excalidraw/index.css';

window.PrimeFacesExcalidraw = {
    React,
    createRoot,
    Excalidraw,
    MainMenu,
    WelcomeScreen,
    Footer,
    CaptureUpdateAction,
    MIME_TYPES,
    THEME,
    convertToExcalidrawElements,
    exportToBlob,
    exportToCanvas,
    exportToSvg,
    restore,
    serializeAsJSON
};
