package com.example.ecommerce.service.payment.wechat;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class WechatPayXmlUtils {

    private WechatPayXmlUtils() {
    }

    public static String toXml(Map<String, String> params) {
        StringBuilder builder = new StringBuilder("<xml>");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            builder.append('<').append(entry.getKey()).append('>');
            builder.append("<![CDATA[").append(entry.getValue()).append("]]>");
            builder.append("</").append(entry.getKey()).append('>');
        }
        builder.append("</xml>");
        return builder.toString();
    }

    public static Map<String, String> fromXml(String xml) {
        try {
            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            NodeList nodes = document.getDocumentElement().getChildNodes();
            Map<String, String> result = new HashMap<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                Node node = nodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    result.put(node.getNodeName(), node.getTextContent());
                }
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid WeChat XML payload", e);
        }
    }
}
