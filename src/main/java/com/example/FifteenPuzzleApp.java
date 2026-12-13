package com.example;

import javax.swing.*;

public class FifteenPuzzleApp 
{
    public static void main( String[] args )
    {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Fifteen Pazzle");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new FifteenPuzzlePanel());
            frame.setSize(600, 700);
            frame.setMinimumSize(new java.awt.Dimension(400, 500));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
