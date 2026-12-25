package com.getmoddevice.glassvaultlauncher.data.icons

import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import javax.xml.XMLConstants
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser

/**
 * Parses standard Android icon pack `appfilter.xml` files locally without network calls.
 * Supports `<item component="ComponentInfo{pkg/cls}" drawable="icon_name" />`,
 * `<iconback>`, `<iconupon>`, and `<scale factor="0.86" />`.
 */
object AppFilterParser {

    fun parse(xmlContent: String): AppFilterConfig {
        if (xmlContent.isBlank()) return AppFilterConfig()
        require(xmlContent.length <= MAX_XML_CHARS) { "appfilter.xml exceeds the 1 MiB safety limit" }

        val mappings = LinkedHashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        val iconUpons = mutableListOf<String>()
        var scaleFactor = 0.86f

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isXIncludeAware = false
            isExpandEntityReferences = false
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        }
        val builder = factory.newDocumentBuilder().apply {
            setEntityResolver { _, _ -> InputSource(StringReader("")) }
        }
        val doc = builder.parse(
            ByteArrayInputStream(xmlContent.toByteArray(StandardCharsets.UTF_8))
        )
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

    private const val MAX_XML_CHARS = 1_048_576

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
