
package com.novelarchive.app.screens.novel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;

public class NovelFlowchartView extends View {

    public static final String START = "START";
    public static final String END = "END";
    public static final String PROCESS = "PROCESS";
    public static final String DECISION = "DECISION";
    public static final String EVENT = "EVENT";

    private static final int BG = 0xFF07152F;
    private static final int NODE = 0xFF10294A;
    private static final int SELECTED = 0xFF24466C;
    private static final int GOLD = 0xFFD6A64B;
    private static final int TEXT = 0xFFEFD79F;
    private static final int MUTED = 0xFF9AABC2;
    private static final int EDGE = 0xFFB9C9DD;

    private static final float NODE_WIDTH = 230f;
    private static final float NODE_HEIGHT = 100f;
    private static final float HIT_PADDING = 24f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Node> nodes = new ArrayList<>();
    private final ArrayList<Edge> edges = new ArrayList<>();

    private Node selectedNode;
    private Node draggingNode;

    private float downX;
    private float downY;
    private float lastX;
    private float lastY;

    private boolean dragging;
    private boolean connectMode;
    private Node connectionSource;

    private float contentWidth = 1200f;
    private float contentHeight = 1600f;

    public interface OnNodeActionListener {
        void onEditNode(String nodeId, String label, String type);
        void onConnectionCreated(String sourceId, String targetId);
    }

    private OnNodeActionListener listener;

    public NovelFlowchartView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setFocusable(true);
        setClickable(true);
    }

    public void setOnNodeActionListener(OnNodeActionListener listener) {
        this.listener = listener;
    }

    public ArrayList<String> getNodeTypes() {
        ArrayList<String> types = new ArrayList<>();
        types.add(START);
        types.add(END);
        types.add(PROCESS);
        types.add(DECISION);
        types.add(EVENT);
        return types;
    }

    public void addNode(String type, String label) {
        String safeType = normalizeType(type);

        float x = 120f + (nodes.size() % 3) * 300f;
        float y = 120f + (nodes.size() / 3) * 180f;

        Node node = new Node(
                UUID.randomUUID().toString(),
                label == null || label.trim().isEmpty()
                        ? defaultLabel(safeType)
                        : label.trim(),
                safeType,
                x,
                y
        );

        nodes.add(node);
        selectedNode = node;
        updateContentSize();
        invalidate();
    }

    public void editSelectedNode(String label, String type) {
        if (selectedNode == null) return;

        selectedNode.label = label == null || label.trim().isEmpty()
                ? defaultLabel(type)
                : label.trim();

        selectedNode.type = normalizeType(type);
        invalidate();
    }

    public void deleteSelectedNode() {
        if (selectedNode == null) return;

        String id = selectedNode.id;

        Iterator<Edge> iterator = edges.iterator();
        while (iterator.hasNext()) {
            Edge edge = iterator.next();
            if (edge.sourceId.equals(id) || edge.targetId.equals(id)) {
                iterator.remove();
            }
        }

        nodes.remove(selectedNode);
        selectedNode = null;
        invalidate();
    }

    public void setConnectMode(boolean enabled) {
        connectMode = enabled;
        connectionSource = null;
        draggingNode = null;
        dragging = false;
        invalidate();
    }

    public boolean isConnectMode() {
        return connectMode;
    }

    public boolean hasSelectedNode() {
        return selectedNode != null;
    }

    public String getSelectedNodeId() {
        return selectedNode == null ? null : selectedNode.id;
    }

    public String getSelectedNodeLabel() {
        return selectedNode == null ? "" : selectedNode.label;
    }

    public String getSelectedNodeType() {
        return selectedNode == null ? PROCESS : selectedNode.type;
    }

    public void connectNodes(String sourceId, String targetId, String label) {
        if (sourceId == null || targetId == null) return;
        if (sourceId.equals(targetId)) return;

        Node source = findNode(sourceId);
        Node target = findNode(targetId);

        if (source == null || target == null) return;

        for (Edge edge : edges) {
            if (edge.sourceId.equals(sourceId)
                    && edge.targetId.equals(targetId)) {
                edge.label = label == null ? "" : label;
                invalidate();
                return;
            }
        }

        edges.add(new Edge(
                sourceId,
                targetId,
                label == null ? "" : label
        ));

        invalidate();
    }

    public void deleteSelectedConnection() {
        if (connectionSource == null) return;

        for (int i = edges.size() - 1; i >= 0; i--) {
            Edge edge = edges.get(i);
            if (edge.sourceId.equals(connectionSource.id)) {
                edges.remove(i);
                break;
            }
        }

        invalidate();
    }

    public void clearDiagram() {
        nodes.clear();
        edges.clear();
        selectedNode = null;
        draggingNode = null;
        connectionSource = null;
        invalidate();
    }

    public String exportJson() {
        JSONObject root = new JSONObject();
        JSONArray nodeArray = new JSONArray();
        JSONArray edgeArray = new JSONArray();

        try {
            root.put("version", 1);

            for (Node node : nodes) {
                JSONObject object = new JSONObject();
                object.put("id", node.id);
                object.put("label", node.label);
                object.put("type", node.type);
                object.put("x", node.x);
                object.put("y", node.y);
                nodeArray.put(object);
            }

            for (Edge edge : edges) {
                JSONObject object = new JSONObject();
                object.put("source", edge.sourceId);
                object.put("target", edge.targetId);
                object.put("label", edge.label);
                edgeArray.put(object);
            }

            root.put("nodes", nodeArray);
            root.put("edges", edgeArray);

        } catch (JSONException e) {
            return "{}";
        }

        return root.toString();
    }

    public void importJson(String json) {
        clearDiagram();

        if (json == null || json.trim().isEmpty()) {
            invalidate();
            return;
        }

        try {
            JSONObject root = new JSONObject(json);
            JSONArray nodeArray = root.optJSONArray("nodes");
            JSONArray edgeArray = root.optJSONArray("edges");

            if (nodeArray != null) {
                for (int i = 0; i < nodeArray.length(); i++) {
                    JSONObject object = nodeArray.getJSONObject(i);

                    Node node = new Node(
                            object.optString("id", UUID.randomUUID().toString()),
                            object.optString("label", "New node"),
                            normalizeType(object.optString("type", PROCESS)),
                            (float) object.optDouble("x", 100),
                            (float) object.optDouble("y", 100)
                    );

                    nodes.add(node);
                }
            }

            if (edgeArray != null) {
                for (int i = 0; i < edgeArray.length(); i++) {
                    JSONObject object = edgeArray.getJSONObject(i);

                    String source = object.optString("source", "");
                    String target = object.optString("target", "");

                    if (findNode(source) != null && findNode(target) != null) {
                        edges.add(new Edge(
                                source,
                                target,
                                object.optString("label", "")
                        ));
                    }
                }
            }

        } catch (JSONException ignored) {
            clearDiagram();
        }

        updateContentSize();
        invalidate();
    }

    private Node findNode(String id) {
        for (Node node : nodes) {
            if (node.id.equals(id)) return node;
        }
        return null;
    }

    private String normalizeType(String type) {
        if (type == null) return PROCESS;

        String value = type.trim().toUpperCase();

        if (START.equals(value)
                || END.equals(value)
                || PROCESS.equals(value)
                || DECISION.equals(value)
                || EVENT.equals(value)) {
            return value;
        }

        return PROCESS;
    }

    private String defaultLabel(String type) {
        switch (normalizeType(type)) {
            case START:
                return "Start";
            case END:
                return "End";
            case DECISION:
                return "Decision?";
            case EVENT:
                return "Story event";
            default:
                return "Process";
        }
    }

    private void updateContentSize() {
        float maxX = 1200f;
        float maxY = 1600f;

        for (Node node : nodes) {
            maxX = Math.max(maxX, node.x + NODE_WIDTH + 150f);
            maxY = Math.max(maxY, node.y + NODE_HEIGHT + 150f);
        }

        contentWidth = maxX;
        contentHeight = maxY;

        setMinimumWidth((int) contentWidth);
        setMinimumHeight((int) contentHeight);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize((int) contentWidth, widthMeasureSpec);
        int height = resolveSize((int) contentHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.drawColor(BG);

        drawGrid(canvas);
        drawEdges(canvas);

        for (Node node : nodes) {
            drawNode(canvas, node);
        }

        if (connectionSource != null) {
            drawConnectionHint(canvas);
        }
    }

    private void drawGrid(Canvas canvas) {
        paint.setColor(0xFF142A45);
        paint.setStrokeWidth(1f);
        paint.setStyle(Paint.Style.STROKE);

        for (int x = 0; x < contentWidth; x += 50) {
            canvas.drawLine(x, 0, x, contentHeight, paint);
        }

        for (int y = 0; y < contentHeight; y += 50) {
            canvas.drawLine(0, y, contentWidth, y, paint);
        }

        paint.setStyle(Paint.Style.FILL);
    }

    private void drawNode(Canvas canvas, Node node) {
        float left = node.x;
        float top = node.y;
        float right = left + NODE_WIDTH;
        float bottom = top + NODE_HEIGHT;

        paint.setColor(node == selectedNode ? SELECTED : NODE);
        paint.setStyle(Paint.Style.FILL);

        if (START.equals(node.type) || END.equals(node.type)) {
            RectF rect = new RectF(left, top, right, bottom);
            canvas.drawRoundRect(rect, 48f, 48f, paint);

        } else if (DECISION.equals(node.type)) {
            Path diamond = new Path();
            diamond.moveTo((left + right) / 2f, top);
            diamond.lineTo(right, (top + bottom) / 2f);
            diamond.lineTo((left + right) / 2f, bottom);
            diamond.lineTo(left, (top + bottom) / 2f);
            diamond.close();
            canvas.drawPath(diamond, paint);

        } else if (EVENT.equals(node.type)) {
            RectF rect = new RectF(left, top, right, bottom);
            canvas.drawRoundRect(rect, 12f, 12f, paint);

        } else {
            RectF rect = new RectF(left, top, right, bottom);
            canvas.drawRoundRect(rect, 18f, 18f, paint);
        }

        paint.setColor(node == selectedNode ? GOLD : 0xFF7891B0);
        paint.setStrokeWidth(node == selectedNode ? 4f : 2f);
        paint.setStyle(Paint.Style.STROKE);

        if (DECISION.equals(node.type)) {
            Path diamond = new Path();
            diamond.moveTo((left + right) / 2f, top);
            diamond.lineTo(right, (top + bottom) / 2f);
            diamond.lineTo((left + right) / 2f, bottom);
            diamond.lineTo(left, (top + bottom) / 2f);
            diamond.close();
            canvas.drawPath(diamond, paint);
        } else {
            canvas.drawRoundRect(
                    new RectF(left, top, right, bottom),
                    START.equals(node.type) || END.equals(node.type) ? 48f : 18f,
                    START.equals(node.type) || END.equals(node.type) ? 48f : 18f,
                    paint
            );
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(MUTED);
        paint.setTextSize(19f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);

        canvas.drawText(
                node.type,
                (left + right) / 2f,
                top + 27f,
                paint
        );

        paint.setColor(TEXT);
        paint.setTextSize(24f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        drawWrappedText(
                canvas,
                node.label,
                (left + right) / 2f,
                top + 57f,
                NODE_WIDTH - 35f
        );

        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawWrappedText(
            Canvas canvas,
            String value,
            float centerX,
            float firstY,
            float maxWidth
    ) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) return;

        String[] words = text.split("\\s+");
        ArrayList<String> lines = new ArrayList<>();

        StringBuilder line = new StringBuilder();

        for (String word : words) {
            String candidate = line.length() == 0
                    ? word
                    : line + " " + word;

            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }

        if (line.length() > 0) lines.add(line.toString());

        int limit = Math.min(lines.size(), 2);

        for (int i = 0; i < limit; i++) {
            String lineText = lines.get(i);

            if (i == 1 && lines.size() > 2) {
                lineText += "...";
            }

            canvas.drawText(
                    lineText,
                    centerX,
                    firstY + i * 28f,
                    paint
            );
        }
    }

    private void drawEdges(Canvas canvas) {
        for (Edge edge : edges) {
            Node source = findNode(edge.sourceId);
            Node target = findNode(edge.targetId);

            if (source == null || target == null) continue;

            float sx = source.x + NODE_WIDTH / 2f;
            float sy = source.y + NODE_HEIGHT / 2f;
            float tx = target.x + NODE_WIDTH / 2f;
            float ty = target.y + NODE_HEIGHT / 2f;

            float dx = tx - sx;
            float dy = ty - sy;
            float length = (float) Math.sqrt(dx * dx + dy * dy);

            if (length < 1f) continue;

            float ux = dx / length;
            float uy = dy / length;

            float startX = sx + ux * 75f;
            float startY = sy + uy * 45f;
            float endX = tx - ux * 75f;
            float endY = ty - uy * 45f;

            paint.setColor(EDGE);
            paint.setStrokeWidth(4f);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawLine(startX, startY, endX, endY, paint);
            paint.setStyle(Paint.Style.FILL);

            drawArrowHead(canvas, startX, startY, endX, endY);

            if (edge.label != null && !edge.label.trim().isEmpty()) {
                paint.setColor(GOLD);
                paint.setTextSize(20f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);

                canvas.drawText(
                        edge.label,
                        (startX + endX) / 2f,
                        (startY + endY) / 2f - 10f,
                        paint
                );

                paint.setTextAlign(Paint.Align.LEFT);
            }
        }
    }

    private void drawArrowHead(
            Canvas canvas,
            float sx,
            float sy,
            float ex,
            float ey
    ) {
        float angle = (float) Math.atan2(ey - sy, ex - sx);
        float size = 18f;

        Path arrow = new Path();
        arrow.moveTo(ex, ey);
        arrow.lineTo(
                ex - size * (float) Math.cos(angle - Math.PI / 6),
                ey - size * (float) Math.sin(angle - Math.PI / 6)
        );
        arrow.lineTo(
                ex - size * (float) Math.cos(angle + Math.PI / 6),
                ey - size * (float) Math.sin(angle + Math.PI / 6)
        );
        arrow.close();

        paint.setColor(EDGE);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(arrow, paint);
    }

    private void drawConnectionHint(Canvas canvas) {
        paint.setColor(GOLD);
        paint.setTextSize(22f);
        paint.setTypeface(Typeface.DEFAULT_BOLD);

        canvas.drawText(
                "Select another node to connect",
                connectionSource.x,
                connectionSource.y - 18f,
                paint
        );
    }

    private Node findNodeAt(float x, float y) {
        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node node = nodes.get(i);

            if (x >= node.x - HIT_PADDING
                    && x <= node.x + NODE_WIDTH + HIT_PADDING
                    && y >= node.y - HIT_PADDING
                    && y <= node.y + NODE_HEIGHT + HIT_PADDING) {
                return node;
            }
        }

        return null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                downY = y;
                lastX = x;
                lastY = y;

                Node touched = findNodeAt(x, y);

                if (connectMode) {
                    if (touched == null) return true;

                    if (connectionSource == null) {
                        connectionSource = touched;
                        selectedNode = touched;
                    } else {
                        if (connectionSource.id.equals(touched.id)) {
                            connectionSource = null;
                        } else {
                            if (listener != null) {
                                listener.onConnectionCreated(
                                        connectionSource.id,
                                        touched.id
                                );
                            } else {
                                connectNodes(
                                        connectionSource.id,
                                        touched.id,
                                        ""
                                );
                            }

                            connectionSource = null;
                            connectMode = false;
                        }
                    }

                    invalidate();
                    return true;
                }

                selectedNode = touched;
                draggingNode = touched;
                dragging = touched != null;

                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (dragging && draggingNode != null) {
                    float dx = x - lastX;
                    float dy = y - lastY;

                    draggingNode.x = Math.max(0f, draggingNode.x + dx);
                    draggingNode.y = Math.max(0f, draggingNode.y + dy);

                    updateContentSize();
                    invalidate();
                }

                lastX = x;
                lastY = y;
                return true;

            case MotionEvent.ACTION_UP:
                if (dragging && draggingNode != null) {
                    float moved = Math.abs(x - downX) + Math.abs(y - downY);

                    if (moved < 12f && listener != null) {
                        listener.onEditNode(
                                draggingNode.id,
                                draggingNode.label,
                                draggingNode.type
                        );
                    }
                }

                dragging = false;
                draggingNode = null;
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                draggingNode = null;
                return true;
        }

        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private static class Node {
        String id;
        String label;
        String type;
        float x;
        float y;

        Node(String id, String label, String type, float x, float y) {
            this.id = id;
            this.label = label;
            this.type = type;
            this.x = x;
            this.y = y;
        }
    }

    private static class Edge {
        String sourceId;
        String targetId;
        String label;

        Edge(String sourceId, String targetId, String label) {
            this.sourceId = sourceId;
            this.targetId = targetId;
            this.label = label;
        }
    }
}
