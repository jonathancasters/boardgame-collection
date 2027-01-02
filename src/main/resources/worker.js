// Shows notifications, also when the app is closed. It keeps no pages.
self.addEventListener("push", (event) => {
    const { title, text, subject, address } = event.data.json();
    event.waitUntil(self.registration.showNotification(title, {
        body: text,
        tag: subject,
        renotify: true,
        icon: "/icons/icon-192.png",
        badge: "/icons/badge.png",
        data: address,
    }));
});

self.addEventListener("notificationclick", (event) => {
    event.notification.close();
    const address = new URL(event.notification.data, self.location.origin);
    if (address.origin === self.location.origin) event.waitUntil(self.clients.openWindow(address));
});
