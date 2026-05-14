const admin = require("firebase-admin");
const {onValueCreated} = require("firebase-functions/v2/database");

admin.initializeApp();

exports.notifyArrivingBus = onValueCreated("/pings/{routeId}/{pingId}", async (event) => {
  const ping = event.data.val();
  if (!ping || ping.confidence === "LOW" || !ping.reporterName) {
    return;
  }

  const routeId = event.params.routeId;
  const routeSnap = await admin.database().ref(`/routes/${routeId}`).once("value");
  const route = routeSnap.val();
  if (!route || !Array.isArray(route.stops) || !Array.isArray(route.avgTravelMins)) {
    return;
  }

  const pingIndex = route.stops.findIndex((stop) => stop.id === ping.stopId);
  if (pingIndex < 0) {
    return;
  }

  let elapsed = 0;
  const messages = [];
  for (let index = pingIndex + 1; index < route.stops.length; index += 1) {
    elapsed += Number(route.avgTravelMins[index - 1] || 0);
    if (elapsed > 0 && elapsed < 15) {
      const stop = route.stops[index];
      messages.push(
        admin.messaging().send({
          topic: `route_${routeId}`,
          notification: {
            title: "Bus arriving soon",
            body: `Bus arriving at ${stop.name} in ~${elapsed} mins - reported by ${ping.reporterName}.`
          },
          data: {
            routeId,
            stopId: stop.id,
            reporterName: ping.reporterName,
            etaMinutes: String(elapsed)
          }
        })
      );
    }
  }

  await Promise.all(messages);
});
