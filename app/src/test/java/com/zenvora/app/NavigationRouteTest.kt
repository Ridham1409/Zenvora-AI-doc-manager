package com.zenvora.app

import com.zenvora.app.presentation.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationRouteTest {

    @Test
    fun screenRoutes_staticRoutes_areCorrect() {
        assertEquals("splash", Screen.Splash.route)
        assertEquals("home", Screen.Home.route)
        assertEquals("documents", Screen.Documents.route)
        assertEquals("search", Screen.Search.route)
        assertEquals("settings", Screen.Settings.route)
    }

    @Test
    fun documentDetail_createRoute_formatsCorrectly() {
        val docId = "doc-12345-uuid"
        val expected = "document_detail/doc-12345-uuid"
        assertEquals(expected, Screen.DocumentDetail.createRoute(docId))
    }

    @Test
    fun pdfViewer_createRoute_formatsCorrectly() {
        val docId = "pdf-67890-uuid"
        val expected = "pdf_viewer/pdf-67890-uuid"
        assertEquals(expected, Screen.PdfViewer.createRoute(docId))
    }

    @Test
    fun pdfPageGallery_createRoute_formatsCorrectly() {
        val docId = "pdf-67890-uuid"
        val expected = "pdf_page_gallery/pdf-67890-uuid"
        assertEquals(expected, Screen.PdfPageGallery.createRoute(docId))
    }

    @Test
    fun documents_createRoute_withAndWithoutCategory() {
        assertEquals("documents?categoryId=finance", Screen.Documents.createRoute("finance"))
        assertEquals("documents?folderId=folder-123", Screen.Documents.createRoute(folderId = "folder-123"))
        assertEquals("documents?categoryId=finance&folderId=folder-123", Screen.Documents.createRoute("finance", "folder-123"))
        assertEquals("documents", Screen.Documents.createRoute(null))
    }
}

