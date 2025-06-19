package com.MenesesFilipe;

import se.michaelthelin.spotify.SpotifyApi;
import se.michaelthelin.spotify.model_objects.credentials.AuthorizationCodeCredentials;
import se.michaelthelin.spotify.model_objects.miscellaneous.CurrentlyPlaying;
import se.michaelthelin.spotify.model_objects.specification.PlaylistSimplified;
import se.michaelthelin.spotify.requests.authorization.authorization_code.AuthorizationCodeRequest;
import se.michaelthelin.spotify.requests.authorization.authorization_code.AuthorizationCodeUriRequest;

import java.net.URI;
import java.util.Arrays;
import java.util.Timer;
import java.util.TimerTask;

public class SpotifyApp {
    private static final String CLIENT_ID = "2ea91699f2304578b83f1e5629b292cd";
    private static final String CLIENT_SECRET = "f9c5140dca62478caed759a8b99f4de1";
    private static final URI REDIRECT_URI = URI.create("http://127.0.0.1:8888/callback");

    private static String previousTrackUri = null;
    //private static final URI REDIRECT_URI = URI.create("http://127.0.0.1:8000/callback");

    public static void main(String[] args) throws Exception {

        SpotifyApi spotifyApi = new SpotifyApi.Builder()
                .setClientId(CLIENT_ID)
                .setClientSecret(CLIENT_SECRET)
                .setRedirectUri(REDIRECT_URI)
                .build();

        AuthorizationCodeUriRequest uriRequest = spotifyApi.authorizationCodeUri()
                .scope("user-read-playback-state playlist-modify-public playlist-modify-private playlist-read-private")
                .build();

        URI authUri = uriRequest.execute();
        System.out.println("1. Open in browser: " + authUri);
        System.out.println("2. Paste the 'code' here:");

        String code = new java.util.Scanner(System.in).nextLine();

        AuthorizationCodeRequest codeRequest = spotifyApi.authorizationCode(code).build();
        AuthorizationCodeCredentials creds = codeRequest.execute();

        spotifyApi.setAccessToken(creds.getAccessToken());
       // spotifyApi.setRefreshToken(creds.getRefreshToken());


        //

        // Set up continuous polling every 10 seconds
        Timer timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                try {
                    checkAndAddCurrentSong(spotifyApi);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, 0, 10000);  // Poll every 10 seconds
    }

    private static void checkAndAddCurrentSong(SpotifyApi spotifyApi) throws Exception {
        // Get currently playing track
        CurrentlyPlaying playing = spotifyApi.getUsersCurrentlyPlayingTrack().build().execute();
        if (playing == null || playing.getItem() == null) {
            System.out.println("No track is currently playing.");
            return;
        }

        String currentTrackUri = playing.getItem().getUri();

        if (!currentTrackUri.equals(previousTrackUri)) {
            System.out.println("New track: " + playing.getItem().getName());

            // Add to "Spanish" playlist if it's not already added
            PlaylistSimplified[] playlists = spotifyApi.getListOfCurrentUsersPlaylists().limit(50).build().execute().getItems();
            String spanishPlaylistId = Arrays.stream(playlists)
                    .filter(p -> p.getName().equalsIgnoreCase("roman"))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Playlist 'roman' not found"))
                    .getId();

            // Add the track to the playlist
            spotifyApi.addItemsToPlaylist(spanishPlaylistId, new String[]{currentTrackUri}).build().execute();
            System.out.println("Added to 'roman' playlist!");

            // Update the previous track URI to the new one
            previousTrackUri = currentTrackUri;
        }
    }
}
