# Event Weather Guard 🌦️

A Spring Boot backend service that helps event organizers determine if it is safe to hold outdoor events. This service consumes live weather data from OpenWeatherMap, filters it for a specific event time window, and applies deterministic rules to classify the event as **Safe**, **Risky**, or **Unsafe**.

## 🚀 Features

* **Smart Analysis**: Classifies events based on real-time weather conditions (Rain, Thunderstorms, High Winds).
* **Time-Window Filtering**: Only considers weather forecasts that overlap with the specific start and end time of the event.
* **Severity Scoring**: Calculates a numeric risk score (0-100) based on weather intensity.
* **Alternate Recommendations**: Suggests a better time window (next day) if the current slot is deemed "Unsafe".
* **Robust Error Handling**: Handles API rate limits (429), invalid coordinates, and date-range logic.

---

## 🛠️ Setup Instructions

### Prerequisites
* **Java 17** or higher
* **Maven** 3.6+
* **OpenWeatherMap API Key** (Free tier)

### Installation
1.  **Clone the repository**
    ```bash
    git clone [https://github.com/Sachin-2003-hub/event-weather-guard.git](https://github.com/Sachin-2003-hub/event-weather-guard.git)
    cd event-weather-guard
    ```

2.  **Configure your API Key**
    Open `src/main/resources/application.properties` and add your OpenWeatherMap API key:
    ```properties
    weather.api.key=YOUR_ACTUAL_API_KEY_HERE
    weather.api.url=[https://api.openweathermap.org/data/2.5](https://api.openweathermap.org/data/2.5)
    ```

3.  **Build and Run**
    ```bash
    mvn clean install
    mvn spring-boot:run
    ```
    The server will start on `http://localhost:8080`.

---

## 🧠 Weather Classification Logic

The system prioritizes safety by evaluating weather hazards in the following order:



| Status | Trigger Condition                                        | Severity Score |
| :--- |:---------------------------------------------------------| :--- |
| ❌ **Unsafe** | **Thunderstorm** (Codes 2xx), **Rain Probability > 70%** | 100 |
| ❌ **Unsafe** | **Wind Speed > 40 km/h**                                 | 90 |
| ⚠️ **Risky** | **Rain Probability > 60%**                               | 60 |
| ✅ **Safe** | **Clear / Mild Weather**                                 | 0 |


---

## 📡 API Usage & Test Scenarios

### **Endpoint:** `POST /event-forecast`

#### **Scenario 1: Safe (Clear Weather)**
**Request:**
```json
{
  "name": "Morning Walk",
  "location": { "latitude": 51.5074, "longitude": -0.1278 },
  "start_time": "2026-02-17T12:00:00",
  "end_time": "2026-02-17T15:00:00"
}
```
**Response:**
```json
{
  "classification": "Safe",
  "summary": "Conditions look good.",
  "reason": [
    "No significant weather hazards detected."
  ],
  "event_window_forecast": [
    {
      "time": "2026-02-17 12:00:00",
      "rain_prob": 0,
      "wind_kmh": 24.95,
      "weather_code": 802
    }
  ],
  "severity_score": 0,
  "alternate_time_recommendation": null
}
```
---

#### **Scenario 2: Risky**
**Request:**
```json
{
  "name": "Ski Resort Event",
  "location": {
    "latitude": 40.7608,
    "longitude": -111.8910
  },
  "start_time": "2026-02-19T00:01:00",
  "end_time": "2026-02-19T03:00:00"
}
```
**Response:**
```json
{
  "classification": "Risky",
  "summary": "Weather conditions may impact event.",
  "reason": [
    "High chance of rain (100%)"
  ],
  "event_window_forecast": [
    {
      "time": "2026-02-19 00:00:00",
      "rain_prob": 100,
      "wind_kmh": 13.9,
      "weather_code": 601
    }
  ],
  "severity_score": 60,
  "alternate_time_recommendation": null
}
```
---

## 🧪 Edge Case Handling

1.  **API Rate Limiting**: Detects OpenWeatherMap `429 Too Many Requests` and returns a `503 Service Unavailable`.
2.  **Invalid Coordinates**: Validates latitudes [-90, 90] and longitudes [-180, 180].
3.  **Inverted Timelines**: Prevents processing if `end_time` is before `start_time`.
4.  **Date Boundaries**:
    * **Past Dates**: Rejects requests for events in the past.
    * **Distant Future**: Rejects requests beyond the 5-day forecast limit of the free API.
5.  **Short Events**: Correctly maps events shorter than 3 hours to the relevant forecast block.

---

## Automated Testing
The project includes a comprehensive JUnit/Mockito test suite. To run the automated tests, execute:
 ```bash
    mvn test 
   ```
**Unit Tests covered:**: 
1.  shouldReturnSafe_WhenWeatherIsClear
2. shouldReturnUnsafe_WhenThunderstormDetected
3. shouldReturnUnsafe_WhenWindIsTooHigh
4. shouldReturnRisky_WhenHighChanceOfRain
5. shouldReturnUnsafe_WithAlternateTimeRecommendation

---
## 🚀 Testing with Postman
I have included a Postman collection file in the root directory: `Event_Weather_Guard.postman_collection.json`.

1. Import this file into Postman.
2. Ensure the application is running (`mvn spring-boot:run`).
3. Use the pre-configured POST request to test different coordinates and timestamps.

## ⚖️ Key Assumptions & Trade-offs

* **3-Hour Granularity**: The free OpenWeatherMap API provides data in 3-hour increments. The system maps event windows to these blocks.
* **Timezones**: Input times are assumed to be local to the event location.
* **Statelessness**: No database is used to ensure the application remains lightweight and fast.
* **Unit Conversion**:Wind speed is converted from m/s to km/h using $v_{km/h} = v_{m/s} \times 3.6$.