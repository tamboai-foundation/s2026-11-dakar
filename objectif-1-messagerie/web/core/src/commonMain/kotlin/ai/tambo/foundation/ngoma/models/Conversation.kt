package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Conversation : TModel<Conversation>() {

    var title    = TextField().default("")
    var unread   = IntField().default(0)
    var pinned   = IntField().default(0)
    var muted    = IntField().default(0)
    var archived = IntField().default(0)

    // Ajout du participant et du type 
    var type = TextField().default("private")
    var membersJson = TextField().default("[]")


    @TMignore var title_ by title
    @TMignore var unread_ by unread
    @TMignore var pinned_ by pinned
    @TMignore var muted_ by muted
    @TMignore var archived_ by archived

    @TMignore var type_ by type
    @TMignore var membersJson_ by membersJson

    companion object {
        val tms by lazy { Tms(Conversation::class) }
    }
}