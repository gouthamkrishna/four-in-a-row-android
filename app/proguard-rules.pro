# Keep no-arg constructor on GameViewModel for ViewModelProvider reflection under R8
-keep class com.fourinarow.game.ui.GameViewModel {
    public <init>();
}
