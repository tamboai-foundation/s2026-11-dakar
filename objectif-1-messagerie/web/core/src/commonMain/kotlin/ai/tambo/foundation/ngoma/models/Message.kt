package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.advanced.BoolField
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Message : TModel<Message>() {

    var conversationId = TextField().default("")
    var senderId = TextField().default("")
    var content = TextField().default("")
    var isEdited = BoolField().default(false)
    var createdAt = TextField().default("")
    var updatedAt = TextField().default("")

    @TMignore var conversationId_ by conversationId
    @TMignore var senderId_ by senderId
    @TMignore var content_ by content
    @TMignore var isEdited_ by isEdited
    @TMignore var createdAt_ by createdAt
    @TMignore var updatedAt_ by updatedAt

    companion object {
        val tms by lazy { Tms(Message::class) }
    }
}