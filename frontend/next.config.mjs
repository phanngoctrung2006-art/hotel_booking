const services = {
  auth: process.env.USER_URL || `http://127.0.0.1:${process.env.USER_SERVICE_PORT || 8081}`,
  rooms: process.env.ROOM_URL || `http://127.0.0.1:${process.env.ROOM_SERVICE_PORT || 8082}`,
  bookings: process.env.BOOKING_URL || `http://127.0.0.1:${process.env.BOOKING_SERVICE_PORT || 8083}`,
  notifications: process.env.NOTIFICATION_URL || `http://127.0.0.1:${process.env.NOTIFICATION_SERVICE_PORT || 8084}`,
};

export default {
  async rewrites() {
    return Object.entries(services).map(([route, host]) => ({
      source: "/api/" + route + "/:path*",
      destination: host + "/api/" + route + "/:path*",
    }));
  },
};
