package app.fmx.recipes

/** A small builder so recipes read as a sequence of flags. */
internal class Args(
    private val items: MutableList<String> = mutableListOf(),
) {
    fun flag(
        name: String,
        value: String,
    ): Args =
        apply {
            items.add(name)
            items.add(value)
        }

    fun switch(name: String): Args = apply { items.add(name) }

    fun extend(more: List<String>): Args = apply { items.addAll(more) }

    /** A local file, and only a local file: a crafted playlist must not reach the network. */
    fun input(path: String): Args = flag("-protocol_whitelist", "file,pipe,crypto").flag("-i", url(path))

    fun output(path: String): Args = apply { items.add(url(path)) }

    /** One more output, for a tool that writes many files. */
    fun outputMore(path: String): Args = apply { items.add(url(path)) }

    /** The last output of many: the plan expects no single length. */
    fun outputDone(): Plan = Plan(items.toList(), null, null)

    fun expect(
        secs: Double?,
        memoryLimit: Long? = null,
    ): Plan = Plan(items.toList(), secs, memoryLimit)

    fun build(): List<String> = items.toList()

    companion object {
        fun url(path: String): String = "file:$path"

        fun base(): Args =
            Args()
                .switch("-hide_banner")
                .switch("-nostdin")
                .switch("-y")
                .flag("-loglevel", "error")
                .flag("-progress", "pipe:1")
                .switch("-nostats")

        fun of(vararg parts: String): List<String> = parts.toList()
    }
}
