package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class PostComment : TModel<PostComment>() {

    var postId    = IntField().default(0)
    var authorId  = IntField().default(0)
    var parentId  = IntField().default(0)
    var text      = TextField().default("")
    var time      = TextField().default("0")
    var edited    = IntField().default(0)
    var deleted   = IntField().default(0)
    var likesJson = TextField().default("[]")

    @TMignore var postId_    by postId
    @TMignore var authorId_  by authorId
    @TMignore var parentId_  by parentId
    @TMignore var text_      by text
    @TMignore var time_      by time
    @TMignore var edited_    by edited
    @TMignore var deleted_   by deleted
    @TMignore var likesJson_ by likesJson

    companion object {
        val tms by lazy { Tms(PostComment::class) }
    }
}