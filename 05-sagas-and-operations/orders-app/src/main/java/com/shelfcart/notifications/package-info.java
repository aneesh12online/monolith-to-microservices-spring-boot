/** Telling customers what happened. Knows nothing about orders except its events. */
@org.springframework.modulith.ApplicationModule(allowedDependencies = {"orders"})
package com.shelfcart.notifications;
