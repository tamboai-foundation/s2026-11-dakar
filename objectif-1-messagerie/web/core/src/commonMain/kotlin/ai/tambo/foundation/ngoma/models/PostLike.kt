package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.base.*
import ai.tambo.tmodeler.field.common.*
import ai.tambo.tmodeler.field.advanced.*
import ai.tambo.tmodeler.field.operation.*
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class PostLike : TModel<PostLike>() {
    var post = ModelField(Post::class)
    var user = ModelField(User::class)

    @TMignore var post_ by post
    @TMignore var user_ by user

    companion object {
        val tms by lazy { Tms(PostLike::class) }
    }
}
