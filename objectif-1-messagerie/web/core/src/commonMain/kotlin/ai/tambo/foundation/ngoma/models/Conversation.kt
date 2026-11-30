package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.advanced.BoolField
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Conversation : TModel<Conversation>() {

    var title = TextField().default("")
    var participantIds = TextField().default("")
    var createdBy = TextField().default("")
    var lastMessageAt = TextField().default("")
    var createdAt = TextField().default("")
    var pinned = BoolField().default(false)
    var muted = BoolField().default(false)
    var archived = BoolField().default(false)

    @TMignore var title_ by title
    @TMignore var participantIds_ by participantIds
    @TMignore var createdBy_ by createdBy
    @TMignore var lastMessageAt_ by lastMessageAt
    @TMignore var createdAt_ by createdAt
    @TMignore var pinned_ by pinned
    @TMignore var muted_ by muted
    @TMignore var archived_ by archived

    companion object {
        val tms by lazy { Tms(Conversation::class) }
    }
}
