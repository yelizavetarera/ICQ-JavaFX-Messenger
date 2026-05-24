package protocol;

public class XMLProtocol {

    public static String createMessage(
            String type,
            String from,
            String to,
            String text
    ) {

        return "<message>" +
                "<type>" + type + "</type>" +
                "<from>" + from + "</from>" +
                "<to>" + to + "</to>" +
                "<text>" + text + "</text>" +
                "</message>";
    }

    public static String createMediaMessage(
            String type,
            String from,
            String to,
            String fileName,
            String data
    ) {
        return "<message>" +
                "<type>" + type + "</type>" +
                "<from>" + from + "</from>" +
                "<to>" + to + "</to>" +
                "<fileName>" + fileName + "</fileName>" +
                "<data>" + data + "</data>" +
                "</message>";
    }

    public static String getType(String xml) {
        return getTagValue(xml, "type");
    }

    public static String getFrom(String xml) {
        return getTagValue(xml, "from");
    }

    public static String getTo(String xml) {
        return getTagValue(xml, "to");
    }

    public static String getText(String xml) {
        return getTagValue(xml, "text");
    }

    private static String getTagValue(String xml, String tag) {

        String startTag = "<" + tag + ">";
        String endTag = "</" + tag + ">";

        int start = xml.indexOf(startTag) + startTag.length();
        int end = xml.indexOf(endTag);

        return xml.substring(start, end);
    }

    public static String getFileName(String xml) {
        return getTagValue(xml, "fileName");
    }

    public static String getData(String xml) {
        return getTagValue(xml, "data");
    }
}