package dev.italopaulino.droidtunes.core.network.testing

const val SEARCH_SONGS_RESPONSE: String = """
{
    "resultCount": 1,
    "results": [
        {
            "trackId": 123,
            "trackName": "Hello",
            "artistName": "Adele",
            "collectionName": "25",
            "artworkUrl100": "https://artwork.com/100x100bb.jpg",
            "previewUrl": "https://preview.com/hello.mp3",
            "trackTimeMillis": 200000
        }
    ]
}
"""

const val ALBUM_WITH_SONGS_RESPONSE: String = """
{
    "resultCount": 3,
    "results": [
        {
            "wrapperType": "collection",
            "collectionType": "Album",
            "collectionId": 123,
            "collectionName": "Test Album",
            "artistName": "Test Artist",
            "artworkUrl100": "https://artwork.com/100x100bb.jpg",
            "trackCount": 2,
            "releaseDate": "2024-01-01T07:00:00Z",
            "primaryGenreName": "Pop"
        },
        {
            "wrapperType": "track",
            "kind": "song",
            "trackId": 10,
            "trackName": "Song 1",
            "artistName": "Test Artist",
            "collectionName": "Test Album",
            "collectionId": 123,
            "artworkUrl100": "https://artwork.com/100x100bb.jpg",
            "previewUrl": "https://preview.com/1.mp3",
            "trackTimeMillis": 200000,
            "trackNumber": 1
        },
        {
            "wrapperType": "track",
            "kind": "song",
            "trackId": 11,
            "trackName": "Song 2",
            "artistName": "Test Artist",
            "collectionName": "Test Album",
            "collectionId": 123,
            "artworkUrl100": "https://artwork.com/100x100bb.jpg",
            "previewUrl": "https://preview.com/2.mp3",
            "trackTimeMillis": 250000,
            "trackNumber": 2
        }
    ]
}
"""

const val EMPTY_RESULTS_RESPONSE: String = """
{
    "resultCount": 0,
    "results": []
}
"""

const val INVALID_JSON_RESPONSE: String = "invalid json"
