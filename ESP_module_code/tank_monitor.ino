#include <WiFi.h>
#include <WebServer.h>

const char* ssid = "NOOR 2F -2.4G";
const char* password = "earthc137";

// Static IP
IPAddress local_IP(192, 168, 1, 210);
IPAddress gateway(192, 168, 1, 1);
IPAddress subnet(255, 255, 255, 0);

WebServer server(80);

// Fake test value
float fakeDistance = 10.0;

// Direction control
bool increasing = true;

// API endpoint
void handleStatus() {

  String json =
    "{\"distance\": " + String(fakeDistance, 1) + "}";

  server.send(200, "application/json", json);

  Serial.println(json);
}

void setup() {

  Serial.begin(115200);

  WiFi.mode(WIFI_STA);

  if (!WiFi.config(local_IP, gateway, subnet)) {
    Serial.println("Static IP Failed");
  }

  WiFi.begin(ssid, password);

  Serial.print("Connecting");

  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }

  Serial.println();
  Serial.println("Connected!");

  Serial.print("ESP32 IP: ");
  Serial.println(WiFi.localIP());

  server.on("/status", handleStatus);

  server.begin();

  Serial.println("Server started");
}

void loop() {

  server.handleClient();

  // Animate value
  if (increasing) {
    fakeDistance += 1.5;

    if (fakeDistance >= 100.0) {
      increasing = false;
    }

  } else {

    fakeDistance -= 1.5;

    if (fakeDistance <= 10.0) {
      increasing = true;
    }
  }

  delay(200);
}