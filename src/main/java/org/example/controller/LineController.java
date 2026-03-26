package org.example.controller;

import org.example.Main;
import org.example.model.Location;
import org.example.service.FirestoreService;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class LineController {

    @GetMapping("/")
    public String healthCheck() {
        return "The service is up and running!";
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody String body) {
        try {
            JSONObject payload = new JSONObject(body);
            JSONArray events = payload.getJSONArray("events");

            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);
                String eventType = event.getString("type");
                String userId = event.getJSONObject("source").getString("userId");

                if ("follow".equals(eventType)) {
                    // User added the bot → save to friends collection
                    FirestoreService.saveUserId(userId);
                    System.out.println("New user followed: " + userId);

                } else if ("message".equals(eventType)) {
                    JSONObject message = event.getJSONObject("message");

                    if ("location".equals(message.getString("type"))) {
                        // User shared location → save and send AQI notification
                        double latitude = message.getDouble("latitude");
                        double longitude = message.getDouble("longitude");

                        FirestoreService.saveUserLocation(userId, latitude, longitude);
                        System.out.println("Location saved for user " + userId + ": " + latitude + ", " + longitude);

                        // Send AQI notification immediately
                        Main.fetchAndNotifyUsers(new Location(latitude, longitude));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok("OK");
    }
}
