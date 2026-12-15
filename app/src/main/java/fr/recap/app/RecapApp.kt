package fr.recap.app

import android.app.Application
import fr.recap.app.data.Store
import fr.recap.app.notify.Reminder

class RecapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Reminder.createChannel(this)
        Reminder.schedule(this)
    }
}
