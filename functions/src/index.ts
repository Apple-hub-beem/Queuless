import { onDocumentUpdated } from "firebase-functions/v2/firestore";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import * as admin from "firebase-admin";

admin.initializeApp();

export const onQueueCalled = onDocumentUpdated("queues/{queueId}", async (event) => {
    const before = event.data?.before.data();
    const after = event.data?.after.data();

    if (!before || !after) return null;
    if (before.status === after.status) return null;
    if (after.status !== "called") return null;

    const studentId = after.studentId;
    const office = after.office;
    const queueNumber = after.queueNumber;

    const prefix = office === "Registrar" ? "R" : "A";
    const formattedNumber = `${prefix}-${String(queueNumber).padStart(3, "0")}`;

    const usersSnapshot = await admin.firestore()
        .collection("users")
        .where("studentId", "==", studentId)
        .get();

    if (usersSnapshot.empty) return null;

    const fcmToken = usersSnapshot.docs[0].data().fcmToken;
    if (!fcmToken) return null;

    const message = {
        token: fcmToken,
        notification: {
            title: "It's your turn! 📢",
            body: `Queue ${formattedNumber} — Please proceed to ${office} Office now.`,
        },
        android: {
            priority: "high" as const,
            notification: {
                sound: "default",
                channelId: "queue_notifications",
            },
        },
        data: {
            queueId: event.params.queueId,
            office: office,
            queueNumber: String(queueNumber),
        },
    };

    try {
        const response = await admin.messaging().send(message);
        await event.data?.after.ref.update({ notificationSent: true });
        return response;
    } catch (error) {
        console.error("Error sending notification:", error);
        return null;
    }
});

export const onNotificationCreated = onDocumentCreated("notifications/{notifId}", async (event) => {
    const data = event.data?.data();
    if (!data || data.sent) return null;

    const message = {
        token: data.token,
        notification: {
            title: data.title,
            body: data.body,
        },
        android: {
            priority: "high" as const,
            notification: {
                sound: "default",
                channelId: "queue_notifications",
            },
        },
    };

    try {
        const response = await admin.messaging().send(message);
        await event.data?.ref.update({ sent: true });
        return response;
    } catch (error) {
        console.error("Error sending notification:", error);
        return null;
    }
});