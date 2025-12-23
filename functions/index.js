// functions/index.js
const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

/**
 * Send push notification when a notification document is created
 */
exports.sendPushNotification = functions.firestore
  .document('notifications/{notificationId}')
  .onCreate(async (snap, context) => {
    try {
      const notification = snap.data();
      const userId = notification.userId;
      
      // Get user's FCM token
      const userDoc = await admin.firestore()
        .collection('users')
        .doc(userId)
        .get();
      
      if (!userDoc.exists) {
        console.log('User not found:', userId);
        return null;
      }
      
      const fcmToken = userDoc.data().fcmToken;
      
      if (!fcmToken) {
        console.log('No FCM token for user:', userId);
        return null;
      }
      
      // Build notification payload
      const payload = {
        token: fcmToken,
        notification: {
          title: notification.title || 'CPMS Notification',
          body: notification.body || '',
        },
        data: {
          type: notification.type || 'info',
          projectId: notification.projectId || '',
          taskId: notification.taskId || '',
          notificationId: context.params.notificationId
        },
        android: {
          priority: 'high',
          notification: {
            sound: 'default',
            color: '#4A148C',
            channelId: 'cpms_notifications'
          }
        },
        apns: {
          payload: {
            aps: {
              sound: 'default',
              badge: 1
            }
          }
        }
      };
      
      // Send the notification
      const response = await admin.messaging().send(payload);
      console.log('Successfully sent notification:', response);
      
      return response;
    } catch (error) {
      console.error('Error sending notification:', error);
      return null;
    }
  });

/**
 * Send push notification when a task is assigned
 */
exports.sendTaskAssignmentPush = functions.firestore
  .document('companies/{companyId}/projects/{projectId}/tasks/{taskId}')
  .onUpdate(async (change, context) => {
    try {
      const before = change.before.data();
      const after = change.after.data();
      
      // Check if assignedTo changed
      if (before.assignedTo !== after.assignedTo && after.assignedTo) {
        const userId = after.assignedTo;
        
        // Get user's FCM token
        const userDoc = await admin.firestore()
          .collection('users')
          .doc(userId)
          .get();
        
        if (!userDoc.exists || !userDoc.data().fcmToken) {
          return null;
        }
        
        // Get project name
        const projectDoc = await admin.firestore()
          .collection('companies')
          .doc(context.params.companyId)
          .collection('projects')
          .doc(context.params.projectId)
          .get();
        
        const projectTitle = projectDoc.data().title || 'Project';
        const taskTitle = after.title || 'Task';
        
        const payload = {
          token: userDoc.data().fcmToken,
          notification: {
            title: 'New Task Assigned',
            body: `You've been assigned to '${taskTitle}' in ${projectTitle}`
          },
          data: {
            type: 'assign',
            projectId: context.params.projectId,
            taskId: context.params.taskId,
            companyId: context.params.companyId
          }
        };
        
        await admin.messaging().send(payload);
        console.log('Task assignment notification sent');
      }
      
      return null;
    } catch (error) {
      console.error('Error in task assignment notification:', error);
      return null;
    }
  });