from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

SAIDA = Path("installer")
SAIDA.mkdir(exist_ok=True)

TAM = 256
img = Image.new("RGBA", (TAM, TAM), (0, 0, 0, 0))
desenho = ImageDraw.Draw(img)

# Fundo azul arredondado com uma borda mais clara.
desenho.rounded_rectangle(
    (4, 4, TAM - 5, TAM - 5),
    radius=52,
    fill=(24, 74, 122, 255),
    outline=(65, 125, 180, 255),
    width=4,
)

# Monograma "CN".
fonte = ImageFont.truetype(r"C:\Windows\Fonts\segoeuib.ttf", 128)
texto = "CN"
caixa = desenho.textbbox((0, 0), texto, font=fonte)
largura = caixa[2] - caixa[0]
altura = caixa[3] - caixa[1]
x = (TAM - largura) / 2 - caixa[0]
y = (TAM - altura) / 2 - caixa[1] - 6
desenho.text((x, y), texto, font=fonte, fill=(255, 255, 255, 255))

# Pequeno traço verde na base, como um "check" estilizado.
desenho.rounded_rectangle(
    (78, 202, 178, 210),
    radius=4,
    fill=(72, 187, 120, 255),
)

img.save(SAIDA / "icone.png")
img.save(
    SAIDA / "icone.ico",
    sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
)
print(SAIDA / "icone.ico")
