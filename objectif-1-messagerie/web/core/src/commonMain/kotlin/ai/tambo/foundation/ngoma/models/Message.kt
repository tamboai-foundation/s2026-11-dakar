package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.field.base.*
import ai.tambo.tmodeler.field.common.*
import ai.tambo.tmodeler.field.advanced.*
import ai.tambo.tmodeler.field.operation.*
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Message : TModel<Message>() {
    var conversation = ModelField(Conversation::class)
    var author = ModelField(User::class)
    var replyTo = ModelField(Message::class)
    var text = TextField().default("")
    var time = TextField().default("0")
    var edited = IntField().default(0)
    var deleted = IntField().default(0)
    var attachment = TextField().default("")

    @TMignore var conversation_ by conversation
    @TMignore var author_ by author
    @TMignore var replyTo_ by replyTo
    @TMignore var text_ by text
    @TMignore var time_ by time
    @TMignore var edited_ by edited
    @TMignore var deleted_ by deleted
    @TMignore var attachment_ by attachment

    companion object {
        val tms by lazy { Tms(Message::class) }
    }
}
