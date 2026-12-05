package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.base.*
import ai.tambo.tmodeler.field.common.*
import ai.tambo.tmodeler.field.advanced.*
import ai.tambo.tmodeler.field.operation.*
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class ConversationMember : TModel<ConversationMember>() {
    var conversation = ModelField(Conversation::class)
    var user = ModelField(User::class)
    var role = TextField().default("member")
    var joinedAt = TextField().default("0")

    @TMignore var conversation_ by conversation
    @TMignore var user_ by user
    @TMignore var role_ by role
    @TMignore var joinedAt_ by joinedAt

    companion object {
        val tms by lazy { Tms(ConversationMember::class) }
    }
}
