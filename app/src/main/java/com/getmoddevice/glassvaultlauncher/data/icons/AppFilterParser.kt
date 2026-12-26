package com.getmoddevice.glassvaultlauncher.data.icons

import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser

/**
 * Parses standard Android icon pack `appfilter.xml` files locally without network calls.
 * Hardened against XXE, entity expansion, and oversized XML payloads.
 */
object AppFilterParser {

    const val MAX_XML_BYTES = 2 * 1024 * 1024

    fun parse(xmlContent: String): AppFilterConfig {
        if (xmlContent.isBlank()) return AppFilterConfig()
        val bytes = xmlContent.toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_XML_BYTES) { "appfilter.xml exceeds maximum size (2 MB)" }

        val mappings = LinkedHashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        val iconUpons = mutableListOf<String>()
        var scaleFactor = 0.86f

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isXIncludeAware = false
            isExpandEntityReferences = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
        val root = doc.documentElement ?: return AppFilterConfig()
        val children = root.childNodes

        for (i in 0 until children.length) {
            val node = children.item(i) as? Element ?: continue
            when (node.tagName.lowercase()) {
                "item" -> {
                    val component = node.getAttribute("component").trim()
                    val drawable = node.getAttribute("drawable").trim()
                    if (component.isNotEmpty() && drawable.isNotEmpty()) {
                        mappings[component] = drawable
                        extractPackageFromComponent(component)?.let { pkg ->
                            mappings.putIfAbsent(pkg, drawable)
                        }
                    }
                }
                "iconback" -> collectElementImgAttributes(node, iconBacks)
                "iconupon" -> collectElementImgAttributes(node, iconUpons)
                "scale" -> {
                    val rawFactor = node.getAttribute("factor").toFloatOrNull()
                    if (rawFactor != null && rawFactor in 0.4f..1.2f) {
                        scaleFactor = rawFactor
                    }
                }
            }
        }

        return AppFilterConfig(
            mappings = mappings,
            iconBacks = iconBacks,
            iconUpons = iconUpons,
            scaleFactor = scaleFactor
        )
    }

    fun parse(parser: XmlPullParser): AppFilterConfig {
        val mappings = LinkedHashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        val iconUpons = mutableListOf<String>()
        var scaleFactor = 0.86f

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.lowercase()) {
                    "item" -> {
                        val component = parser.getAttributeValue(null, "component")?.trim().orEmpty()
                        val drawable = parser.getAttributeValue(null, "drawable")?.trim().orEmpty()
                        if (component.isNotEmpty() && drawable.isNotEmpty()) {
                            mappings[component] = drawable
                            extractPackageFromComponent(component)?.let { pkg ->
                                mappings.putIfAbsent(pkg, drawable)
                            }
                        }
                    }
                    "iconback" -> collectImgAttributes(parser, iconBacks)
                    "iconupon" -> collectImgAttributes(parser, iconUpons)
                    "scale" -> {
                        val rawFactor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                        if (rawFactor != null && rawFactor in 0.4f..1.2f) {
                            scaleFactor = rawFactor
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return AppFilterConfig(
            mappings = mappings,
            iconBacks = iconBacks,
            iconUpons = iconUpons,
            scaleFactor = scaleFactor
        )
    }

    private fun collectElementImgAttributes(el: Element, target: MutableList<String>) {
        val attrs = el.attributes
        for (i in 0 until attrs.length) {
            val attr = attrs.item(i)
            if (attr.nodeName.startsWith("img", ignoreCase = true)) {
                val value = attr.nodeValue?.trim().orEmpty()
                if (value.isNotEmpty()) target += value
            }
        }
    }

    private fun collectImgAttributes(parser: XmlPullParser, target: MutableList<String>) {
        for (i in 0 until parser.attributeCount) {
            val name = parser.getAttributeName(i)
            if (name.startsWith("img", ignoreCase = true)) {
                val value = parser.getAttributeValue(i)?.trim().orEmpty()
                if (value.isNotEmpty()) target += value
            }
        }
    }

    fun extractPackageFromComponent(component: String): String? {
        val inner = component.removePrefix("ComponentInfo{").removeSuffix("}")
        val slash = inner.indexOf('/')
        return if (slash > 0) inner.substring(0, slash) else null
    }
}
