package com.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Random;

public class FifteenPuzzlePanel extends JPanel {
    private enum State { PLAYING, SOLVED }

    /* Палитра */
    private static final Color COLOR_BG = new Color(22, 22, 38);
    private static final Color COLOR_BOARD = new Color(38, 38, 60);
    private static final Color COLOR_BOARD_EDGE = new Color(70, 70, 110);
    private static final Color COLOR_TEXT = new Color(30, 30, 45);
    private static final Color COLOR_WIN = new Color(80, 220, 120);
    private static final Color COLOR_GOLD = new Color(255, 215, 80);

    /* Данные */
    private final Random rnd = new Random();

    private int size = 4;
    private int[][] board;
    private final Map<Integer, Point2D.Float> tilePos = new HashMap<>();
    private int moves;
    private int seconds;
    private State state = State.PLAYING;

    /* UI */
    private final BoardCanvas canvas;
    private final JLabel movesLabel = new JLabel("Moves: 0");
    private final JLabel timeLabel = new JLabel("Time: 00:00");
    private final JComboBox<String> sizeBox = new JComboBox<>(new String[]{"3 x 3", "4 x 4", "5 x 5"});
    private final JButton shuffleButton = new JButton("Shuffle");

    /* Таймеры */
    private final Timer animTimer;
    private final Timer clock;

    /* Конструктор*/ 
    public FifteenPuzzlePanel() {
        setLayout(new BorderLayout());
        setBackground(COLOR_BG);

        canvas = new BoardCanvas();

        //Заголовок
        for (JLabel l : new JLabel[]{movesLabel, timeLabel}) {
            l.setForeground(new Color(220, 220, 240));
            l.setFont(new Font("SansSerif", Font.BOLD, 15));
        }

        sizeBox.setSelectedIndex(1); //4x4
        sizeBox.setFocusable(false);
        sizeBox.addActionListener(e -> {
            size = sizeBox.getSelectedIndex() + 3;
            startNewGame();
        });

        shuffleButton.setFocusPainted(false);
        shuffleButton.addActionListener(e -> startNewGame());
        shuffleButton.setMnemonic(KeyEvent.VK_S);

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        left.add(movesLabel);
        left.add(timeLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(sizeBox);
        right.add(shuffleButton);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);

        //Анимация 60 кадров в с
        animTimer = new Timer(16, e -> {
            updateVisuaPositions();
            canvas.repaint();

        });
        animTimer.start();

        //Часы
        clock = new Timer(1000, e -> {
            seconds++;
            updateLabels();
        });

        registerKeyBindings();
        startNewGame();

    }
    /* Ввод */
    private void registerKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("UP"), "up");
        im.put(KeyStroke.getKeyStroke("DOWN"), "down");
        im.put(KeyStroke.getKeyStroke("LEFT"), "left");
        im.put(KeyStroke.getKeyStroke("RIGHT"), "right");
        im.put(KeyStroke.getKeyStroke("R"), "shuffle");
        im.put(KeyStroke.getKeyStroke("SPACE"), "shuffle");

        am.put("up", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {arrowMove(0, -1);}
        });
        am.put("down", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {arrowMove(0, 1);}
        });
        am.put("left", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {arrowMove(-1, 0);}
        });
        am.put("right", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {arrowMove(1, 0);}
        });
        am.put("shuffle", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {startNewGame();}
        });
        
    }

    /* Клавиша "стрелка двигает костяшку в указанном направлении в пустую клеткую" */
    private void arrowMove(int dx, int dy) {
        if (state != State.PLAYING) return;
        int[] blank = findBlank();
        int tc = blank[0] - dx;
        int tr = blank[1] - dy;
        if (tc < 0 || tc >= size || tr < 0 || tr >= size) return;
        moveTile(tc, tr);

    }

    private void handleClick(int mx, int my) {
        if (state != State.PLAYING) return;

        int w = canvas.getWidth();
        int h = canvas.getHeight();
        int boardSize = Math.min(w, h);
        int cell = boardSize / size;
        int offX = (w - boardSize) / 2;
        int offY = (h - boardSize) / 2;

        int c = (mx - offX) / cell;
        int r = (my - offY) / cell;
        if (c < 0 || c >+ size || r < 0 || r >= size) return;

        int[] blank = findBlank();
        if (Math.abs(blank[0] - c) + Math.abs(blank[1] - r) == 1) {
            moveTile(c, r);
        }
    }

    /* Логика */
    private int[] findBlank() {
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (board[r][c] == 0) return new int[]{c, r};
        throw new IllegalStateException("Нет пустой клетки");
    }

    private void moveTile(int col, int row) {
        int[] blank = findBlank();
        board[blank[1]][blank[0]] = board[row][col];
        board[row][col] = 0;
        moves++;
        updateLabels();
        checkWin();
    }

    private boolean isSolved() {
        int expect = 1;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (r == size - 1 && c == size - 1) return board[r][c] == 0;
                if (board[r][c] != expect++) return false;
            }

        }
        return true;
    }

    private void checkWin() {
        if(state == State.PLAYING && isSolved()) {
            state = State.SOLVED;
            clock.stop();
            updateLabels();
        }
    }

    /* Новая партия:  сброс + тасование из решенного состояния случайными ходами */
    private void startNewGame() {
        board = new int[size][size];
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                board[r][c] = (r ==size - 1 && c == size - 1) ? 0 : r * size + c + 1;


        shuffleBoard();
        if(isSolved()) { startNewGame(); return;}

        //Сброс визуальных позиций мгновенно
        tilePos.clear();
        for (int r= 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (board[r][c] != 0)
                    tilePos.put(board[r][c], new Point2D.Float(c, r));
                
        moves = 0;
        seconds = 0;
        state = State.PLAYING;
        clock.restart();
        updateLabels();
        canvas.repaint();
    }

    /* Случайные допустимые зоды из решенного состояния - гарантирк=ует решаемость */
    private void shuffleBoard() {
        int[] blank = {size - 1, size - 1};
        int lastDx = 0, lastDy = 0;

        int[][]dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int iterations = size * size * 60;

        for (int i = 0; i < iterations; i++) {
            List<int[]> valid = new ArrayList<>(4);
            for (int[] d : dirs) {
                int nc = blank[0] + d[0];
                int nr = blank[1] + d[1];
                if (nc < 0 || nc >= size || nr < 0 || nr >= size) continue;
                if (d[0] == -lastDx && d[1] == -lastDy) continue; //не откатываем ход
                valid.add(d);

            }
            if (valid.isEmpty()) continue;

            int[] d = valid.get(rnd.nextInt(valid.size()));
            int nc = blank[0] + d[0];
            int nr = blank[1] + d[1];

            board[blank[1]][blank[0]] = board[nr][nc];
            board[nr][nc] = 0;
            blank[0] = nc;
            blank[1] = nr;
            lastDx = d[0];
            lastDy = d[1];
        }
    }

    /* Анимация */
    private void updateVisuaPositions() {
        final float EASE = 0.35f;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int v =  board[r][c];
                if (v == 0) continue;

                Point2D.Float p = tilePos.get(v);
                if (p == null) {
                    tilePos.put(v, new Point2D.Float(c, r));
                    continue;
                }
                float dx = c -p.x;
                float dy = r -p.y;
                if (Math.abs(dx) < 0.01f && Math.abs(dy) < 0.01f) {
                    p.x = c;
                    p.y = r;
                } else {
                    p.x += dx * EASE;
                    p.y += dy * EASE;
                }
            }
        }
    }

    /* Заголовок */
    private void updateLabels() {
        movesLabel.setText("Moves: " + moves);
        int m = seconds / 60;
        int s = seconds % 60;
        timeLabel.setText(String.format("Time: %02d:%02d", m, s));
    }

    /* Игровое поле */
    private class BoardCanvas extends JPanel {
        BoardCanvas() {
            setOpaque(false);
            addMouseListener(new MouseAdapter(){
                @Override public void mousePressed(MouseEvent e) {
                    handleClick(e.getX(), e.getY());
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int boardSize = Math.min(w, h);
            int cell = boardSize / size;
            int offX = (w - boardSize) / 2;
            int offY = (h - boardSize) / 2;

            //Подложка поля
            g2.setColor(COLOR_BOARD);
            g2.fillRoundRect(offX, offY, boardSize, boardSize, 20, 20);
            g2.setColor(COLOR_BOARD_EDGE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(offX, offY, boardSize, boardSize, 20, 20);

            // Невидимая сетка
            g2.setColor(new Color(255, 255, 255, 12));
            for (int i = 1; i < size; i++) {
                g2.drawLine(offX + i * cell, offY, offX + i * cell, offY + boardSize);
                g2.drawLine(offX, offY + i * cell, offX + boardSize, offX + i * cell);
            }

            //Костяшки (плавные координаты)
            for (int v = 1; v < size * size; v++) {
                Point2D.Float p = tilePos.get(v);
                if (p == null) continue;

                Graphics2D gt = (Graphics2D) g2.create();
                gt.translate(offX + p.x * cell, offY + p.y * cell);
                drawTile(gt, cell, v);
                gt.dispose();
            }

            if (state == State.SOLVED) drawWinOverlay(g2, offX, offY, boardSize);

        }

        private void drawTile(Graphics2D g2, int cell, int value) {
            int pad = Math.max(4, cell / 16);
            int x = pad, y = pad, s = cell - 2 * pad;

            // Цвет по значению - радужный градиент по всей палитре
            float hue = (value - 1f) / Math.max(1f, size * size - 2) * 0.85f;
            Color base = Color.getHSBColor(hue, 0.52f, 0.92f);
            Color top = base.brighter();
            
            //Тень
            g2.setPaint(new GradientPaint(x,y, top, x, y + s, base));
            g2.fillRoundRect(x, y, s, s, 16, 16);

            //Верхний блик 
            g2.setColor(new Color(255, 255, 255, 90));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(x + 8, y + 4, x + s - 8, y + 4);

            //Номер
            g2.setColor(COLOR_TEXT);
            g2.setFont(new Font("SansSerif", Font.BOLD, (int) (s * 0.44)));
            String txt = String.valueOf(value);
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + (s - fm.stringWidth(txt)) / 2;
            int ty = y + (s + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(txt, tx, ty);

        }

        private void drawWinOverlay(Graphics2D g2, int offX, int offY, int boardSize) {
            // Зеленая подсветка
            g2.setColor(new Color(COLOR_WIN.getRed(), COLOR_WIN.getGreen(), COLOR_WIN.getBlue(),70));
            g2.fillRoundRect(offX, offY, boardSize, boardSize, 20, 20);

            // Золотая рамка
            g2.setColor(COLOR_GOLD);
            g2.setStroke(new BasicStroke(4f));
            g2.drawRoundRect(offX + 2, offY + 2, boardSize - 4, boardSize - 4, 20, 20);

            //Баннер
            String msg = "SOLVED!";
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(28, boardSize / 7)));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(msg);
            int tx = offX + (boardSize - tw) / 2;
            int ty = offY + boardSize / 2 + (fm.getAscent() - fm.getDescent()) / 2;

            g2.setColor(new Color(0, 0, 0, 160));
            g2.fillRoundRect(tx - 24, ty - fm.getAscent() - 12, tw + 48, fm.getHeight() + 24, 20, 20);

            g2.setColor(Color.WHITE);
            g2.drawString(msg, tx, ty);

            //Подпись 
            String sub = moves + " moves " + seconds + "s";
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(14, boardSize / 22)));
            fm = g2.getFontMetrics();
            int sw = fm.stringWidth(sub);
            g2.setColor(COLOR_GOLD);
            g2.drawString(sub, offX + (boardSize - sw) / 2, ty + fm.getHeight() + 8);
        }
    }
}




