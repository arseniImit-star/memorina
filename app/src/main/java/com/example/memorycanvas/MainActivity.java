
package com.example.memorycanvas;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity {

    private TilesView gameView;
    private TextView statusText;
    private TextView pairsText;

    private LinearLayout selectionPanel;
    private LinearLayout gameButtons;

    private int cardCount = 12;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        gameView = findViewById(R.id.gameView);
        statusText = findViewById(R.id.statusText);
        pairsText = findViewById(R.id.pairsText);

        selectionPanel = findViewById(R.id.selectionPanel);
        gameButtons = findViewById(R.id.gameButtons);

        // Кнопка главного меню
        findViewById(R.id.playButton).setOnClickListener(v -> {
            v.setVisibility(View.GONE);
            showSelection();
        });

        // Выбор количества карточек
        findViewById(R.id.count8).setOnClickListener(v -> chooseCount(8));
        findViewById(R.id.count12).setOnClickListener(v -> chooseCount(12));
        findViewById(R.id.count16).setOnClickListener(v -> chooseCount(16));

        // Перезапуск текущей игры
        findViewById(R.id.restartButton).setOnClickListener(v -> {
            startNewGame();
        });

        // Выбор нового количества карточек
        findViewById(R.id.newGameButton).setOnClickListener(v -> {
            showSelection();
        });

        gameView.setGameListener(new TilesView.GameListener() {

            @Override
            public void onProgress(int foundPairs, int totalPairs) {
                pairsText.setText(
                        "Найдено пар: " + foundPairs + " / " + totalPairs
                );
            }

            @Override
            public void onWin() {
                statusText.setText("Победа! Все пары найдены!");
                statusText.setVisibility(View.VISIBLE);
            }
        });
    }

    // Показать выбор количества карточек
    private void showSelection() {
        gameView.setVisibility(View.GONE);
        pairsText.setVisibility(View.GONE);
        statusText.setVisibility(View.GONE);
        gameButtons.setVisibility(View.GONE);

        selectionPanel.setVisibility(View.VISIBLE);
    }

    // Выбор количества карточек
    private void chooseCount(int count) {
        cardCount = count;

        selectionPanel.setVisibility(View.GONE);

        gameView.setVisibility(View.VISIBLE);
        pairsText.setVisibility(View.VISIBLE);
        gameButtons.setVisibility(View.VISIBLE);

        startNewGame();
    }

    // Запуск новой игры
    private void startNewGame() {
        statusText.setVisibility(View.GONE);

        gameView.newGame(cardCount);

        pairsText.setText(
                "Найдено пар: 0 / " + (cardCount / 2)
        );
    }
}
