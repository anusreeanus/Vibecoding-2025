import javax.swing.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
/**
 * A simple Music Player application using Java Swing for the GUI
 * and the Java Sound API for audio playback.
 * This version focuses on loading and playing local WAV files.
 */
public class MusicPlayer extends JFrame implements ActionListener {

    // --- Constants for UI Text ---
    private static final String NO_SONG_LOADED = "No song loaded";
    private static final String PAUSE_TEXT = "Pause";
    private static final String RESUME_TEXT = "Resume";
    private static final String SEARCH_PLACEHOLDER = "Enter song name to search online...";

    // GUI Components
    private final JLabel songLabel;
    private final JButton loadButton, playButton, pauseButton, stopButton, searchButton;
    private final JTextField searchField;

    // Audio Components
    private Clip audioClip;
    private long clipTimePosition;
    private boolean isPaused;

    /**
     * Constructor to set up the main window and GUI components.
     */
    public MusicPlayer() {
        super("Simple Music Player");
        setSize(450, 250);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setLocationRelativeTo(null);
        
        // Initialize player state
        isPaused = false;

        // --- Create GUI Elements ---
        songLabel = new JLabel(NO_SONG_LOADED, SwingConstants.CENTER);
        songLabel.setFont(new Font("Helvetica", Font.BOLD, 12));

        // Panel for control buttons
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 20));

        loadButton = new JButton("Load");
        playButton = new JButton("Play");
        pauseButton = new JButton("Pause");
        stopButton = new JButton("Stop");

        // Register this class as the listener for button clicks
        loadButton.addActionListener(this);
        playButton.addActionListener(this);
        pauseButton.addActionListener(this);
        stopButton.addActionListener(this);

        // Add buttons to the control panel
        controlPanel.add(loadButton);
        controlPanel.add(playButton);
        controlPanel.add(pauseButton);
        controlPanel.add(stopButton);

        // Add components to the main frame
        add(songLabel, BorderLayout.NORTH);
        add(controlPanel, BorderLayout.CENTER);

        // --- Create Web Search Elements ---
        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Online Search"));

        searchField = new JTextField(SEARCH_PLACEHOLDER);
        searchField.setForeground(Color.GRAY);
        searchField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (searchField.getText().equals(SEARCH_PLACEHOLDER)) {
                    searchField.setText("");
                    searchField.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    searchField.setForeground(Color.GRAY);
                    searchField.setText(SEARCH_PLACEHOLDER);
                }
            }
        });

        searchButton = new JButton("Search on YouTube");
        searchButton.addActionListener(this);

        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchButton, BorderLayout.EAST);
        add(searchPanel, BorderLayout.SOUTH);

        // Disable playback controls until a song is loaded
        setPlaybackControlsEnabled(false);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == loadButton) {
            loadSong();
        } else if (e.getSource() == playButton) {
            playSong();
        } else if (e.getSource() == pauseButton) {
            togglePause();
        } else if (e.getSource() == stopButton) {
            stopSong();
        } else if (e.getSource() == searchButton) {
            searchOnline();
        }
    }

    /**
     * Opens a file chooser to select and load a WAV audio file.
     */
    private void loadSong() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select a WAV file");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("WAV Audio Files", "wav"));

        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            stopSong(); // Stop any currently playing song
            // Close previous clip to free up resources
            if (audioClip != null) {
                audioClip.close();
            }
            try {
                AudioInputStream audioStream = AudioSystem.getAudioInputStream(selectedFile);
                audioClip = AudioSystem.getClip();
                audioClip.open(audioStream);

                songLabel.setText(selectedFile.getName());
                setPlaybackControlsEnabled(true);
            } catch (UnsupportedAudioFileException | IOException | LineUnavailableException ex) {
                JOptionPane.showMessageDialog(this, "Error loading song: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                songLabel.setText(NO_SONG_LOADED);
                setPlaybackControlsEnabled(false);
            }
        }
    }

    /** Plays the loaded song from the beginning. */
    private void playSong() {
        if (audioClip != null) {
            // Rewind and play
            audioClip.setMicrosecondPosition(0);
            clipTimePosition = 0;
            isPaused = false;
            audioClip.start();
            pauseButton.setText(PAUSE_TEXT);
        }
    }

    /** Toggles between pausing and resuming the song. */
    private void togglePause() {
        if (audioClip != null && audioClip.isRunning()) {
            clipTimePosition = audioClip.getMicrosecondPosition();
            audioClip.stop();
            isPaused = true;
            pauseButton.setText(RESUME_TEXT);
        } else if (audioClip != null && isPaused) {
            audioClip.setMicrosecondPosition(clipTimePosition);
            audioClip.start();
            isPaused = false;
            pauseButton.setText(PAUSE_TEXT);
        }
    }

    /** Stops playback and rewinds the song to the beginning. */
    private void stopSong() {
        if (audioClip != null) {
            audioClip.stop();
            audioClip.setMicrosecondPosition(0);
            isPaused = false;
            clipTimePosition = 0;
            pauseButton.setText(PAUSE_TEXT);
        }
    }

    /**
     * Takes the text from the search field and opens a YouTube search in the default browser.
     */
    private void searchOnline() {
        String query = searchField.getText();
        if (query == null || query.trim().isEmpty() || query.equals(SEARCH_PLACEHOLDER)) {
            JOptionPane.showMessageDialog(this, "Please enter a song name to search.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // URL-encode the query to handle spaces and special characters, then create the search URL
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.toString());
            String searchUrl = "https://www.youtube.com/results?search_query=" + encodedQuery;

            // Use the Desktop API to open the URL in the user's default browser
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(searchUrl));
            } else {
                JOptionPane.showMessageDialog(this, "Could not open browser. Please search for:\n" + query, "Unsupported Action", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException | URISyntaxException ex) {
            JOptionPane.showMessageDialog(this, "Error opening browser: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Enables or disables the Play, Pause, and Stop buttons. */
    private void setPlaybackControlsEnabled(boolean enabled) {
        playButton.setEnabled(enabled);
        pauseButton.setEnabled(enabled);
        stopButton.setEnabled(enabled);
    }

    /** Main entry point for the application. */
    public static void main(String[] args) {
        // Ensure the GUI is created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new MusicPlayer().setVisible(true));
    }
}
