package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Like : TModel<Like>() {
    var userId = IntField().default(0)
    var postId = IntField().default(0)
    var commentId = IntField().default(0)
    var time = TextField().default("0")
    var type = TextField().default("like")

    @TMignore var userId_ by userId
    @TMignore var postId_ by postId
    @TMignore var commentId_ by commentId
    @TMignore var time_ by time
    @TMignore var type_ by type

    companion object {
        val tms by lazy { Tms(Like::class) }
    }
}